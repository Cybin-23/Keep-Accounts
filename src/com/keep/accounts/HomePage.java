package com.keep.accounts;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** 首页：概览、快捷按钮（支出/收入/转账/预算）、预算进度、储蓄目标、流水 */
public class HomePage implements Page {

    private final MainActivity a;
    private String ym = U.currentMonth();
    private int filterKind = -1;
    private final List<Models.Tx> data = new ArrayList<>();

    public HomePage(MainActivity a) { this.a = a; }

    @Override
    public View build() {
        android.widget.ScrollView root = new android.widget.ScrollView(U.ctx);
        root.setFillViewport(true);
        LinearLayout inner = U.col(U.ctx);
        root.addView(inner, new android.widget.ScrollView.LayoutParams(
                android.widget.ScrollView.LayoutParams.MATCH_PARENT,
                android.widget.ScrollView.LayoutParams.WRAP_CONTENT));
        buildAll(inner);
        return root;
    }

    private void buildAll(LinearLayout inner) {
        Models.Book book = DB.defaultBook();
        long bookId = book == null ? 0 : book.id;
        String m = U.currentMonth();
        double expense = DB.sumExpense(bookId, U.monthStart(m), U.monthEnd(m));
        double income = DB.sumIncome(bookId, U.monthStart(m), U.monthEnd(m));
        double total = DB.totalBalance(bookId);

        // ---- 概览卡片 ----
        LinearLayout card = U.col(a);
        card.setBackgroundColor(Palette.primary);
        card.setPadding(U.dp(16), U.dp(16), U.dp(16), U.dp(16));
        card.addView(U.tv("本月支出", 13, 0xCCFFFFFF, false));
        card.addView(U.tv(U.amount(expense, book == null ? "CNY" : book.currency), 30, 0xFFFFFFFF, true));
        LinearLayout row = U.row(a);
        row.setPadding(0, U.dp(12), 0, 0);
        LinearLayout c1 = U.col(a);
        c1.addView(U.tv("本月收入", 12, 0xCCFFFFFF, false));
        c1.addView(U.tv(U.amount(income, book == null ? "CNY" : book.currency), 15, 0xFFFFFFFF, true));
        LinearLayout c2 = U.col(a);
        c2.setPadding(U.dp(24), 0, 0, 0);
        c2.addView(U.tv("总余额", 12, 0xCCFFFFFF, false));
        c2.addView(U.tv(U.amount(total, book == null ? "CNY" : book.currency), 15, 0xFFFFFFFF, true));
        row.addView(c1, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        row.addView(c2, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        card.addView(row);
        inner.addView(card);

        // ---- 快捷按钮：纯文字居中（支出/收入/转账/预算） ----
        LinearLayout quick = U.row(a);
        quick.setPadding(0, U.dp(10), 0, U.dp(4));
        String[] acts = {"支出", "收入", "转账", "预算"};
        final int[] kinds = {0, 1, 2, -1};
        for (int i = 0; i < acts.length; i++) {
            final int kind = kinds[i];
            TextView b = U.tv(acts[i], 15, 0xFFFFFFFF, true);
            b.setGravity(Gravity.CENTER);
            b.setBackgroundColor(Palette.primary);
            b.setPadding(0, U.dp(12), 0, U.dp(12));
            b.setClickable(true);
            b.setOnClickListener(v -> {
                if (kind >= 0) {
                    Intent it = new Intent(a, AddEdit.class);
                    it.putExtra("kind", kind);
                    a.startActivity(it);
                } else {
                    a.startActivity(new Intent(a, BudgetList.class));
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            lp.rightMargin = U.dp(6);
            if (i == acts.length - 1) lp.rightMargin = 0;
            quick.addView(b, lp);
        }
        inner.addView(quick);

        // ---- 预算进度选项卡（储蓄目标上方） ----
        List<Models.Budget> budgets = DB.budgets(bookId);
        if (!budgets.isEmpty()) {
            LinearLayout head = U.row(a);
            head.setPadding(U.dp(2), U.dp(12), U.dp(2), U.dp(4));
            TextView title = U.tv("预算进度", 15, Palette.text, true);
            head.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            TextView more = U.tv("管理 ›", 12, Palette.primary, false);
            more.setClickable(true);
            more.setOnClickListener(v -> a.startActivity(new Intent(a, BudgetList.class)));
            head.addView(more);
            inner.addView(head);
            int shown = 0;
            for (Models.Budget b : budgets) {
                if (shown >= 3) break;
                if (b.amount <= 0) continue;
                double spent = DB.budgetSpent(b);
                LinearLayout card2 = U.col(a);
                card2.setBackgroundColor(Palette.card);
                card2.setPadding(U.dp(12), U.dp(10), U.dp(12), U.dp(10));
                LinearLayout row2 = U.row(a);
                row2.addView(U.tv(b.name, 14, Palette.text, false),
                        new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
                row2.addView(U.tv(U.money(spent) + " / " + U.money(b.amount), 13, Palette.sub, false));
                card2.addView(row2);
                int pct = (int) Math.min(100, Math.round(spent / b.amount * 100));
                LinearLayout bar = new LinearLayout(a);
                bar.setBackgroundColor(Palette.chipBg);
                View fill = new View(a);
                fill.setBackgroundColor(spent > b.amount ? Palette.expense : Palette.primary);
                bar.addView(fill, new LinearLayout.LayoutParams(0, U.dp(8), Math.max(1, pct)));
                View rest = new View(a);
                rest.setBackgroundColor(Palette.chipBg);
                bar.addView(rest, new LinearLayout.LayoutParams(0, U.dp(8), Math.max(0, 100 - pct)));
                LinearLayout inner2 = U.col(a);
                inner2.setPadding(0, U.dp(6), 0, 0);
                inner2.addView(bar);
                card2.addView(inner2);
                if (spent > b.amount) {
                    TextView over = U.tv("⚠ 已超支 " + U.money(spent - b.amount), 12, Palette.expense, true);
                    over.setPadding(0, U.dp(4), 0, 0);
                    card2.addView(over);
                }
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = U.dp(6);
                card2.setLayoutParams(lp);
                inner.addView(card2);
                shown++;
            }
        }

        // ---- 储蓄目标（单行进度条 + 百分比） ----
        List<Models.Goal> goals = DB.goals(bookId);
        if (!goals.isEmpty()) {
            LinearLayout goalHead = U.row(a);
            goalHead.setPadding(U.dp(2), U.dp(10), U.dp(2), U.dp(2));
            TextView goalTitle = U.tv("储蓄目标", 15, Palette.text, true);
            goalHead.addView(goalTitle, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            TextView goalMore = U.tv("管理 ›", 12, Palette.primary, false);
            goalMore.setClickable(true);
            goalMore.setOnClickListener(v -> a.startActivity(new Intent(a, Goals.class)));
            goalHead.addView(goalMore);
            inner.addView(goalHead);
            for (final Models.Goal g : goals) {
                if (g.done) continue;
                double pct = g.target > 0 ? Math.min(100, g.saved / g.target * 100) : 0;
                LinearLayout rowG = U.row(a);
                rowG.setPadding(U.dp(12), U.dp(8), U.dp(12), U.dp(8));
                rowG.setBackgroundColor(Palette.card);
                rowG.setClickable(true);
                rowG.setOnClickListener(v -> a.startActivity(new Intent(a, Goals.class)));
                rowG.addView(U.tv(g.name, 13, Palette.text, false),
                        new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
                LinearLayout bar = new LinearLayout(a);
                bar.setBackgroundColor(Palette.chipBg);
                LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(0, U.dp(8), 2f);
                barLp.rightMargin = U.dp(8);
                View fill = new View(a);
                fill.setBackgroundColor(g.color);
                bar.addView(fill, new LinearLayout.LayoutParams(0, U.dp(8), (int) Math.max(1, Math.round(pct))));
                View rest = new View(a);
                rest.setBackgroundColor(Palette.chipBg);
                bar.addView(rest, new LinearLayout.LayoutParams(0, U.dp(8), (int) Math.max(0, 100 - Math.round(pct))));
                rowG.addView(bar, barLp);
                rowG.addView(U.tv(Math.round(pct) + "%", 12, Palette.primary, true));
                LinearLayout.LayoutParams lpG = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lpG.bottomMargin = U.dp(6);
                rowG.setLayoutParams(lpG);
                inner.addView(rowG);
            }
        }

        // ---- 月份切换 ----
        LinearLayout monthRow = U.row(a);
        monthRow.setPadding(U.dp(4), U.dp(8), U.dp(4), U.dp(2));
        TextView prev = U.tv("‹", 26, Palette.primary, true);
        prev.setPadding(U.dp(14), 0, U.dp(14), 0);
        prev.setClickable(true);
        prev.setOnClickListener(v -> { ym = U.addMonths(ym + "-01", -1).substring(0, 7); a.refresh(); });
        monthRow.addView(prev);
        TextView cur = U.tv(ym, 17, Palette.text, true);
        cur.setGravity(Gravity.CENTER);
        cur.setClickable(true);
        cur.setOnClickListener(v -> { ym = U.currentMonth(); a.refresh(); });
        monthRow.addView(cur, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        TextView next = U.tv("›", 26, Palette.primary, true);
        next.setPadding(U.dp(14), 0, U.dp(14), 0);
        next.setClickable(true);
        next.setOnClickListener(v -> { ym = U.addMonths(ym + "-01", 1).substring(0, 7); a.refresh(); });
        monthRow.addView(next);
        inner.addView(monthRow);

        // ---- 收支汇总 ----
        double exp = DB.sumExpense(bookId, U.monthStart(ym), U.monthEnd(ym));
        double inc = DB.sumIncome(bookId, U.monthStart(ym), U.monthEnd(ym));
        LinearLayout sumRow = U.row(a);
        sumRow.setPadding(U.dp(4), 0, U.dp(4), U.dp(6));
        sumRow.addView(U.tv("支出 " + U.money(exp), 14, Palette.expense, true),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        sumRow.addView(U.tv("收入 " + U.money(inc), 14, Palette.income, true),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        sumRow.addView(U.tv("结余 " + U.money(inc - exp), 14, Palette.sub, false));
        inner.addView(sumRow);

        // ---- 类型筛选 ----
        LinearLayout chipRow = U.row(a);
        String[] chips = {"全部", "支出", "收入", "转账"};
        final int[] kinds2 = {-1, 0, 1, 2};
        for (int i = 0; i < chips.length; i++) {
            final int k = kinds2[i];
            TextView chip = U.chip(chips[i], k == filterKind);
            chip.setOnClickListener(v -> { filterKind = k; a.refresh(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            lp.rightMargin = U.dp(6);
            if (i == chips.length - 1) lp.rightMargin = 0;
            chipRow.addView(chip, lp);
        }
        inner.addView(chipRow);

        // ---- 流水列表 ----
        data.clear();
        data.addAll(DB.txs(bookId, "date>='" + U.monthStart(ym) + "' AND date<='" + U.monthEnd(ym) + "'" +
                (filterKind >= 0 ? " AND kind=" + filterKind : ""), "date DESC, time DESC, id DESC"));
        if (data.isEmpty()) {
            TextView empty = U.tv("本月暂无记录，点击上方快捷按钮开始记账", 13, Palette.sub, false);
            empty.setPadding(U.dp(12), U.dp(16), 0, U.dp(8));
            inner.addView(empty);
        } else {
            LinearLayout list = U.col(a);
            for (final Models.Tx t : data) {
                LinearLayout rowT = TxRow.txRow(a, t);
                rowT.setOnClickListener(v -> {
                    Intent it = new Intent(a, AddEdit.class);
                    it.putExtra("tx_id", t.id);
                    a.startActivity(it);
                });
                list.addView(rowT);
            }
            inner.addView(list);
        }
    }
}
