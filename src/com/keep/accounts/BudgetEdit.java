package com.keep.accounts;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** 预算编辑：范围（总/分类/标签/成员）、周期、金额、结转 */
public class BudgetEdit extends BaseActivity {

    private Models.Budget b;
    private long bookId;
    private TextView scopeTv, periodTv, rollTv;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Models.Book book = DB.defaultBook();
        bookId = book.id;
        long id = getIntent().getLongExtra("budget_id", 0);
        b = null;
        for (Models.Budget x : DB.budgets(bookId)) if (x.id == id) b = x;
        if (b == null) {
            b = new Models.Budget();
            b.bookId = bookId;
            b.name = "总预算";
            b.scopeType = "all";
            b.period = "monthly";
        }
        build();
    }

    private void build() {
        setup(b.id > 0 ? "编辑预算" : "新建预算", null);
        final EditText nameEt = U.et("预算名称");
        nameEt.setText(b.name);
        style(nameEt);
        container.addView(nameEt);

        final EditText amountEt = U.et("预算金额（本币）");
        amountEt.setText(b.amount == 0 ? "" : String.valueOf(b.amount));
        style(amountEt);
        container.addView(amountEt);

        scopeTv = fieldRow("适用范围", scopeName());
        scopeTv.setOnClickListener(v -> {
            String[] items = {"总预算（全部支出）", "按分类", "按标签"};
            U.listDialog(this, "适用范围", items, w -> {
                if (w == 0) { b.scopeType = "all"; b.scopeId = 0; }
                else if (w == 1) pickScope("category");
                else pickScope("tag");
                scopeTv.setText(scopeName());
            });
        });

        periodTv = fieldRow("预算周期", periodName());
        periodTv.setOnClickListener(v -> U.listDialog(this, "预算周期",
                new String[]{"每月", "每周", "每年", "自定义"}, w -> {
                    if (w == 0) b.period = "monthly";
                    else if (w == 1) b.period = "weekly";
                    else if (w == 2) b.period = "yearly";
                    else {
                        b.period = "custom";
                        U.pickDate(this, b.startDate.isEmpty() ? U.today() : b.startDate, d1 ->
                                U.pickDate(this, b.endDate.isEmpty() ? U.today() : b.endDate, d2 -> {
                                    b.startDate = d1;
                                    b.endDate = d2;
                                    periodTv.setText(periodName());
                                }));
                    }
                    periodTv.setText(periodName());
                }));

        rollTv = fieldRow("超支结转", b.rollover ? "开启" : "关闭");
        rollTv.setOnClickListener(v -> {
            b.rollover = !b.rollover;
            rollTv.setText(b.rollover ? "开启" : "关闭");
        });

        TextView save = U.tv("保存", 16, 0xFFFFFFFF, true);
        save.setGravity(android.view.Gravity.CENTER);
        save.setBackgroundColor(Palette.primary);
        save.setPadding(0, U.dp(14), 0, U.dp(14));
        save.setClickable(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = U.dp(12);
        save.setLayoutParams(lp);
        save.setOnClickListener(v -> {
            String name = nameEt.getText().toString().trim();
            if (name.isEmpty()) { U.toast("请输入名称"); return; }
            double amount;
            try { amount = Double.parseDouble(amountEt.getText().toString().trim()); }
            catch (Exception e) { U.toast("金额无效"); return; }
            b.name = name;
            b.amount = amount;
            if (b.period.equals("custom") && (b.startDate == null || b.startDate.isEmpty())) {
                U.toast("请选择自定义周期起止日期"); return;
            }
            if (b.id == 0) DB.addBudget(b);
            else DB.updateBudget(b);
            U.toast("已保存");
            finish();
        });
        container.addView(save);
    }

    private void pickScope(final String type) {
        long bookId = DB.defaultBook().id;
        String[] names;
        final long[] ids;
        if (type.equals("category")) {
            List<Models.Category> cats = DB.categories(bookId, 0);
            names = new String[cats.size()];
            ids = new long[cats.size()];
            for (int i = 0; i < cats.size(); i++) { names[i] = cats.get(i).icon + " " + cats.get(i).name; ids[i] = cats.get(i).id; }
        } else if (type.equals("tag")) {
            List<Models.Tag> tags = DB.tags(bookId);
            names = new String[tags.size()];
            ids = new long[tags.size()];
            for (int i = 0; i < tags.size(); i++) { names[i] = tags.get(i).name; ids[i] = tags.get(i).id; }
        } else {
            names = new String[0];
            ids = new long[0];
        }
        if (names.length == 0) { U.toast("请先添加对应数据"); return; }
        U.listDialog(this, "选择范围", names, w -> {
            b.scopeType = type;
            b.scopeId = ids[w];
        });
    }

    private String scopeName() {
        if (b.scopeType.equals("all")) return "全部支出";
        String name = "";
        if (b.scopeType.equals("category")) {
            Models.Category c = DB.category(b.scopeId);
            name = c == null ? "" : c.name;
        } else if (b.scopeType.equals("tag")) {
            Models.Tag t = DB.tag(b.scopeId);
            name = t == null ? "" : t.name;
        }
        return name.isEmpty() ? "未选择" : name;
    }

    private String periodName() {
        switch (b.period) {
            case "monthly": return "每月";
            case "weekly": return "每周";
            case "yearly": return "每年";
            default: return "自定义 " + (b.startDate == null ? "" : b.startDate) + " ~ " + (b.endDate == null ? "" : b.endDate);
        }
    }

    private void style(EditText e) {
        e.setPadding(U.dp(12), U.dp(10), U.dp(12), U.dp(10));
        e.setBackgroundColor(Palette.card);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = U.dp(8);
        e.setLayoutParams(lp);
    }

    private TextView fieldRow(String title, String value) {
        LinearLayout row = U.row(this);
        row.setPadding(U.dp(12), U.dp(12), U.dp(12), U.dp(12));
        row.setBackgroundColor(Palette.card);
        row.addView(U.tv(title, 14, Palette.sub, false));
        TextView val = U.tv(value, 14, Palette.text, false);
        val.setGravity(android.view.Gravity.END);
        row.addView(val, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        row.addView(U.tv("›", 16, Palette.sub, false));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = U.dp(8);
        row.setLayoutParams(lp);
        container.addView(row);
        return val;
    }
}
