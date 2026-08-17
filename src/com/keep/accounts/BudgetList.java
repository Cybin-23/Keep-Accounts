package com.keep.accounts;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** 预算列表 */
public class BudgetList extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        build();
    }

    private void build() {
        setup("预算管理", null);
        TextView add = U.tv("＋ 新建预算", 14, 0xFFFFFFFF, true);
        add.setGravity(android.view.Gravity.CENTER);
        add.setBackgroundColor(Palette.primary);
        add.setPadding(0, U.dp(12), 0, U.dp(12));
        add.setClickable(true);
        add.setOnClickListener(v -> startActivity(new Intent(this, BudgetEdit.class)));
        container.addView(add);

        rebuildList();
    }

    private void rebuildList() {
        container.removeViews(1, container.getChildCount() - 1);
        long bookId = DB.defaultBook().id;
        List<Models.Budget> list = DB.budgets(bookId);
        if (list.isEmpty()) {
            TextView empty = U.tv("暂无预算，点击上方新建", 13, Palette.sub, false);
            empty.setPadding(U.dp(12), U.dp(16), 0, U.dp(8));
            container.addView(empty);
            return;
        }
        for (final Models.Budget b : list) {
            double spent = DB.budgetSpent(b);
            String[] rng = DB.budgetRange(b);
            LinearLayout card = U.col(this);
            card.setBackgroundColor(Palette.card);
            card.setPadding(U.dp(12), U.dp(10), U.dp(12), U.dp(10));
            card.setClickable(true);
            card.setOnClickListener(v -> {
                Intent it = new Intent(this, BudgetEdit.class);
                it.putExtra("budget_id", b.id);
                startActivity(it);
            });
            card.setOnLongClickListener(v -> {
                U.confirm(this, "删除预算", "删除「" + b.name + "」？", () -> {
                    DB.deleteBudget(b.id);
                    rebuildList();
                });
                return true;
            });
            LinearLayout row = U.row(this);
            row.addView(U.tv(b.name, 15, Palette.text, true),
                    new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            row.addView(U.tv(U.money(spent) + " / " + U.money(b.amount), 14, Palette.sub, false));
            card.addView(row);
            String periodName = "每月";
            switch (b.period) {
                case "weekly": periodName = "每周"; break;
                case "yearly": periodName = "每年"; break;
                case "custom": periodName = rng[0] + "~" + rng[1]; break;
            }
            TextView p = U.tv("周期：" + periodName + (b.rollover ? " · 结转" : "") + " · " + rng[0] + " ~ " + rng[1], 11, Palette.sub, false);
            p.setPadding(0, U.dp(2), 0, 0);
            card.addView(p);
            int pct = b.amount > 0 ? (int) Math.min(100, Math.round(spent / b.amount * 100)) : 0;
            LinearLayout bar = new LinearLayout(this);
            bar.setBackgroundColor(Palette.chipBg);
            View fill = new View(this);
            fill.setBackgroundColor(spent > b.amount ? Palette.expense : Palette.primary);
            bar.addView(fill, new LinearLayout.LayoutParams(0, U.dp(8), Math.max(1, pct)));
            View rest = new View(this);
            rest.setBackgroundColor(Palette.chipBg);
            bar.addView(rest, new LinearLayout.LayoutParams(0, U.dp(8), Math.max(0, 100 - pct)));
            LinearLayout inner = U.col(this);
            inner.setPadding(0, U.dp(6), 0, 0);
            inner.addView(bar);
            card.addView(inner);
            if (spent > b.amount) {
                TextView over = U.tv("⚠ 已超支 " + U.money(spent - b.amount), 12, Palette.expense, true);
                over.setPadding(0, U.dp(4), 0, 0);
                card.addView(over);
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = U.dp(8);
            card.setLayoutParams(lp);
            container.addView(card);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        rebuildList();
    }
}
