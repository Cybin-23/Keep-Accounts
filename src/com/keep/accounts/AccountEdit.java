package com.keep.accounts;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** 账户编辑：仅 名称/类型/余额/币种/备注/颜色（色块+中文颜色名） */
public class AccountEdit extends BaseActivity {

    private Models.Account acc;
    private long bookId;
    private TextView typeTv, curTv, colorTv;
    private EditText nameEt, balanceEt, noteEt;
    private int selectedColorIdx = 0;

    private static final String[] COLOR_NAMES = {
            "红色", "粉色", "紫色", "靛蓝", "蓝色", "青色",
            "绿色", "翠绿", "黄绿", "橙色", "琥珀", "棕色"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Models.Book book = DB.defaultBook();
        bookId = book.id;
        long id = getIntent().getLongExtra("account_id", 0);
        if (id > 0) acc = DB.account(id);
        else {
            acc = new Models.Account();
            acc.bookId = bookId;
            acc.currency = book.currency;
            acc.color = Palette.CAT_COLORS[0];
        }
        build();
    }

    private void build() {
        setup(acc.id > 0 ? "编辑账户" : "新建账户", null);

        nameEt = U.et("账户名称");
        nameEt.setText(acc.name);
        styleInput(nameEt);
        container.addView(nameEt);

        typeTv = fieldRow("账户类型", DB.typeName(acc.type));
        typeTv.setOnClickListener(v -> U.listDialog(this, "账户类型",
                new String[]{"现金", "储蓄卡", "信用卡", "电子钱包"}, w -> {
                    acc.type = w;
                    typeTv.setText(DB.typeName(w));
                }));

        balanceEt = U.et("账户余额（当前余额）");
        balanceEt.setText(acc.id == 0 ? "" : String.valueOf(acc.balance));
        styleInput(balanceEt);
        container.addView(balanceEt);

        curTv = fieldRow("币种", acc.currency + "（" + currencyName(acc.currency) + "）");
        curTv.setOnClickListener(v -> {
            List<Models.Rate> rates = DB.rates();
            String[] names = new String[rates.size()];
            for (int i = 0; i < rates.size(); i++) names[i] = rates.get(i).code + " " + rates.get(i).name;
            U.listDialog(this, "选择币种", names, w -> {
                acc.currency = rates.get(w).code;
                curTv.setText(acc.currency + "（" + currencyName(acc.currency) + "）");
            });
        });

        noteEt = U.et("备注（可选）");
        noteEt.setText(acc.note);
        styleInput(noteEt);
        container.addView(noteEt);

        // 账户颜色：色块 + 中文颜色名
        for (int i = 0; i < Palette.CAT_COLORS.length; i++) {
            if (acc.color == Palette.CAT_COLORS[i]) selectedColorIdx = i;
        }
        colorTv = U.tv("账户颜色", 14, Palette.sub, false);
        container.addView(colorTv);
        buildColorGrid();

        TextView save = U.tv("保存", 16, 0xFFFFFFFF, true);
        save.setGravity(Gravity.CENTER);
        save.setBackgroundColor(Palette.primary);
        save.setPadding(0, U.dp(14), 0, U.dp(14));
        save.setClickable(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = U.dp(12);
        save.setLayoutParams(lp);
        save.setOnClickListener(v -> save());
        container.addView(save);

        if (acc.id > 0) {
            TextView del = U.tv("归档账户", 14, Palette.expense, true);
            del.setGravity(Gravity.CENTER);
            del.setPadding(0, U.dp(12), 0, U.dp(12));
            del.setClickable(true);
            del.setOnClickListener(v -> U.confirm(this, "归档", "归档后账户将隐藏，交易记录保留", () -> {
                DB.archiveAccount(acc.id);
                U.toast("已归档");
                finish();
            }));
            container.addView(del);
        }
    }

    private void buildColorGrid() {
        android.widget.GridLayout grid = new android.widget.GridLayout(this);
        grid.setColumnCount(4);
        grid.setRowCount(3);
        for (int i = 0; i < Palette.CAT_COLORS.length; i++) {
            final int idx = i;
            final int color = Palette.CAT_COLORS[i];
            TextView swatch = new TextView(this);
            swatch.setBackgroundColor(color);
            swatch.setGravity(Gravity.CENTER);
            swatch.setTextSize(10);
            if (selectedColorIdx == i) {
                swatch.setText("✓");
                swatch.setTextColor(0xFFFFFFFF);
            }
            swatch.setClickable(true);
            swatch.setOnClickListener(v -> {
                selectedColorIdx = idx;
                acc.color = color;
                rebuildColorGrid();
            });
            android.widget.GridLayout.LayoutParams glp = new android.widget.GridLayout.LayoutParams(
                    android.widget.GridLayout.spec(i / 4, 1f), android.widget.GridLayout.spec(i % 4, 1f));
            glp.width = 0;
            glp.height = U.dp(44);
            glp.setMargins(U.dp(3), U.dp(3), U.dp(3), U.dp(3));
            grid.addView(swatch, glp);
        }
        grid.setPadding(U.dp(6), U.dp(6), U.dp(6), U.dp(6));
        grid.setBackgroundColor(Palette.card);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = U.dp(4);
        grid.setLayoutParams(lp);
        container.addView(grid);
        TextView sel = U.tv("当前：" + COLOR_NAMES[selectedColorIdx] + " " + hex(Palette.CAT_COLORS[selectedColorIdx]), 12, Palette.sub, false);
        sel.setPadding(U.dp(2), 0, 0, U.dp(10));
        container.addView(sel);
    }

    private void rebuildColorGrid() {
        // 移除旧的色块与说明，重建
        int count = container.getChildCount();
        int start = -1;
        for (int i = count - 1; i >= 0; i--) {
            if (container.getChildAt(i) == colorTv) { start = i; break; }
        }
        if (start >= 0) {
            while (container.getChildCount() > start + 1) container.removeViewAt(container.getChildCount() - 1);
            buildColorGrid();
        }
    }

    private String currencyName(String code) {
        for (Models.Rate r : DB.rates()) if (r.code.equals(code)) return r.name;
        return "人民币";
    }

    private String hex(int color) {
        return String.format("#%06X", 0xFFFFFF & color);
    }

    private void styleInput(EditText e) {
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
        val.setGravity(Gravity.END);
        row.addView(val, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        row.addView(U.tv("›", 16, Palette.sub, false));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = U.dp(8);
        row.setLayoutParams(lp);
        container.addView(row);
        return val;
    }

    private void save() {
        String name = nameEt.getText().toString().trim();
        if (name.isEmpty()) { U.toast("请输入账户名称"); return; }
        double balance;
        try {
            balance = balanceEt.getText().toString().trim().isEmpty() ? 0 : Double.parseDouble(balanceEt.getText().toString().trim());
        } catch (Exception e) { U.toast("余额无效"); return; }
        acc.name = name;
        acc.balance = balance;
        acc.note = noteEt.getText().toString().trim();
        if (acc.id == 0) {
            acc.initial = balance;
            acc.sort = DB.accounts(bookId, true).size();
            DB.addAccount(acc);
            U.toast("账户已创建");
        } else {
            // 直接更新账户余额（实际余额）
            DB.updateAccount(acc);
            U.toast("已保存");
        }
        finish();
    }
}
