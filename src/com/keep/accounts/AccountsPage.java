package com.keep.accounts;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** 账户页：总余额（含新增账户入口）+ 账户列表 */
public class AccountsPage implements Page {

    private final MainActivity a;
    private final List<Models.Account> data = new ArrayList<>();

    public AccountsPage(MainActivity a) { this.a = a; }

    @Override
    public View build() {
        LinearLayout root = U.col(U.ctx);
        buildAll(root);
        return root;
    }

    private void buildAll(LinearLayout root) {
        Models.Book book = DB.defaultBook();
        long bookId = book.id;
        double total = DB.totalBalance(bookId);

        // 总余额卡片（顶部内嵌新增账户入口）
        LinearLayout card = U.col(a);
        card.setBackgroundColor(Palette.primary);
        card.setPadding(U.dp(16), U.dp(14), U.dp(16), U.dp(14));
        LinearLayout headRow = U.row(a);
        headRow.addView(U.tv("总余额", 14, 0xCCFFFFFF, false),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        TextView addBtn = U.tv("＋新增账户", 13, 0xFFFFFFFF, true);
        addBtn.setBackgroundColor(0x33FFFFFF);
        addBtn.setPadding(U.dp(10), U.dp(4), U.dp(10), U.dp(4));
        addBtn.setClickable(true);
        addBtn.setOnClickListener(v -> a.startActivity(new Intent(a, AccountEdit.class)));
        headRow.addView(addBtn);
        card.addView(headRow);
        card.addView(U.tv(U.amount(total, book.currency), 28, 0xFFFFFFFF, true));
        card.addView(U.tv("记账时选择账户将自动扣款/入账", 11, 0xCCFFFFFF, false));
        root.addView(card);

        // 账户列表
        data.clear();
        data.addAll(DB.accounts(bookId, false));
        ListView lv = new ListView(a);
        lv.setDividerHeight(0);
        lv.setBackgroundColor(Palette.bg);
        lv.setAdapter(new android.widget.BaseAdapter() {
            @Override public int getCount() { return data.size(); }
            @Override public Object getItem(int p) { return data.get(p); }
            @Override public long getItemId(int p) { return data.get(p).id; }
            @Override public View getView(int p, View cv, android.view.ViewGroup parent) {
                return TxRow.accountRow(a, data.get(p));
            }
        });
        lv.setOnItemClickListener((parent, v, pos, id) -> {
            Intent it = new Intent(a, AccountEdit.class);
            it.putExtra("account_id", data.get(pos).id);
            a.startActivity(it);
        });
        root.addView(lv, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
    }
}
