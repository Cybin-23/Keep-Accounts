package com.keep.accounts;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** 多账本管理 */
public class BookManage extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        build();
    }

    private void build() {
        setup("账本管理", null);
        TextView add = U.tv("＋ 新建账本", 14, 0xFFFFFFFF, true);
        add.setGravity(android.view.Gravity.CENTER);
        add.setBackgroundColor(Palette.primary);
        add.setPadding(0, U.dp(12), 0, U.dp(12));
        add.setClickable(true);
        add.setOnClickListener(v -> addBook());
        container.addView(add);
        rebuild();
    }

    private void rebuild() {
        container.removeViews(1, container.getChildCount() - 1);
        List<Models.Book> books = DB.books();
        for (final Models.Book b : books) {
            LinearLayout row = U.row(this);
            row.setPadding(U.dp(12), U.dp(12), U.dp(12), U.dp(12));
            row.setBackgroundColor(Palette.card);
            row.setClickable(true);
            row.setOnClickListener(v -> {
                U.listDialog(this, "账本「" + b.name + "」", new String[]{
                        b.isDefault ? "当前默认账本" : "设为默认账本", "重命名", "删除"}, w -> {
                    if (w == 0 && !b.isDefault) {
                        DB.setDefaultBook(b.id);
                        U.toast("已切换默认账本");
                        rebuild();
                    } else if (w == 1) {
                        U.prompt(this, "新名称", b.name, s -> {
                            if (!s.isEmpty()) { DB.updateBook(b.id, s, b.note, b.currency); rebuild(); }
                        });
                    } else if (w == 2) {
                        if (books.size() == 1) { U.toast("至少保留一个账本"); return; }
                        U.confirm(this, "删除账本", "将删除该账本全部数据，不可恢复！", () -> {
                            DB.deleteBook(b.id);
                            rebuild();
                        });
                    }
                });
            });
            LinearLayout mid = U.col(this);
            mid.addView(U.tv(b.name + (b.isDefault ? "（默认）" : ""), 15,
                    b.isDefault ? Palette.primary : Palette.text, b.isDefault));
            TextView sub = U.tv("本币 " + b.currency + (b.note == null || b.note.isEmpty() ? "" : " · " + b.note), 12, Palette.sub, false);
            sub.setPadding(0, U.dp(2), 0, 0);
            mid.addView(sub);
            row.addView(mid, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            row.addView(U.tv("›", 16, Palette.sub, false));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = U.dp(6);
            row.setLayoutParams(lp);
            container.addView(row);
        }
    }

    private void addBook() {
        final String[] name = {""};
        final String[] currency = {"CNY"};
        U.prompt(this, "账本名称", "", s -> {
            if (s.isEmpty()) return;
            name[0] = s;
            List<Models.Rate> rates = DB.rates();
            String[] names = new String[rates.size()];
            for (int i = 0; i < rates.size(); i++) names[i] = rates.get(i).code + " " + rates.get(i).name;
            U.listDialog(this, "本币", names, w -> {
                currency[0] = rates.get(w).code;
                DB.addBook(name[0], "", currency[0]);
                U.toast("账本已创建（在「流水」中记账，可在任意页面点击账本头切换）");
                rebuild();
            });
        });
    }
}
