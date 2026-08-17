package com.keep.accounts;

import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Calendar;
import java.util.List;

/** 日历：自选日期查看当天账单 */
public class CalendarActivity extends BaseActivity {

    private int year, month; // month 0-based
    private String selDate = U.today();
    private LinearLayout gridHost, detailHost;
    private TextView monthTv;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Calendar c = Calendar.getInstance();
        year = c.get(Calendar.YEAR);
        month = c.get(Calendar.MONTH);
        build();
    }

    private void build() {
        setup("日历", null);

        // 头部：‹ 2025年1月 ›
        LinearLayout head = U.row(this);
        head.setPadding(U.dp(4), U.dp(2), U.dp(4), U.dp(6));
        TextView prev = U.tv("‹", 26, Palette.primary, true);
        prev.setPadding(U.dp(14), 0, U.dp(14), 0);
        prev.setClickable(true);
        prev.setOnClickListener(v -> { prevMonth(); render(); });
        head.addView(prev);
        monthTv = U.tv("", 17, Palette.text, true);
        monthTv.setGravity(Gravity.CENTER);
        monthTv.setClickable(true);
        monthTv.setOnClickListener(v -> pickYear());
        head.addView(monthTv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        TextView next = U.tv("›", 26, Palette.primary, true);
        next.setPadding(U.dp(14), 0, U.dp(14), 0);
        next.setClickable(true);
        next.setOnClickListener(v -> { nextMonth(); render(); });
        head.addView(next);
        container.addView(head);

        // 星期行
        LinearLayout dow = U.row(this);
        String[] names = {"日", "一", "二", "三", "四", "五", "六"};
        for (String n : names) {
            TextView tv = U.tv(n, 12, Palette.sub, false);
            tv.setGravity(Gravity.CENTER);
            dow.addView(tv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        }
        container.addView(dow);

        gridHost = U.col(this);
        container.addView(gridHost);

        detailHost = U.col(this);
        container.addView(detailHost);

        render();
    }

    private void prevMonth() {
        month--;
        if (month < 0) { month = 11; year--; }
    }

    private void nextMonth() {
        month++;
        if (month > 11) { month = 0; year++; }
    }

    private void pickYear() {
        String[] years = new String[20];
        for (int i = 0; i < 20; i++) years[i] = (year - 9 + i) + "年";
        U.listDialog(this, "选择年份", years, w -> {
            year = year - 9 + w;
            render();
        });
    }

    private void render() {
        monthTv.setText(year + "年" + (month + 1) + "月");

        // 月历网格
        gridHost.removeAllViews();
        Calendar cal = Calendar.getInstance();
        cal.set(year, month, 1);
        int firstDow = cal.get(Calendar.DAY_OF_WEEK) - 1; // 0=周日
        int days = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        String today = U.today();
        LinearLayout row = null;
        for (int i = 0; i < 42; i++) {
            if (i % 7 == 0) {
                row = U.row(this);
                gridHost.addView(row);
            }
            final int day = i - firstDow + 1;
            TextView cell = U.tv(day >= 1 && day <= days ? String.valueOf(day) : "", 14, Palette.text, false);
            cell.setGravity(Gravity.CENTER);
            cell.setMinHeight(U.dp(40));
            if (day >= 1 && day <= days) {
                final String d = String.format("%04d-%02d-%02d", year, month + 1, day);
                boolean isSel = d.equals(selDate);
                boolean isToday = d.equals(today);
                if (isSel) {
                    cell.setTextColor(0xFFFFFFFF);
                    cell.setBackgroundColor(Palette.primary);
                } else if (isToday) {
                    cell.setTextColor(Palette.primary);
                    cell.setBackgroundColor(Palette.chipBg);
                }
                cell.setClickable(true);
                cell.setOnClickListener(v -> { selDate = d; render(); });
            }
            row.addView(cell, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        }

        // 当天账单
        detailHost.removeAllViews();
        long bookId = DB.defaultBook().id;
        double exp = DB.sumExpense(bookId, selDate, selDate);
        double inc = DB.sumIncome(bookId, selDate, selDate);
        LinearLayout sum = U.row(this);
        sum.setPadding(U.dp(4), U.dp(10), U.dp(4), U.dp(4));
        sum.addView(U.tv(selDate + "  支出 " + U.money(exp), 14, Palette.expense, true),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        sum.addView(U.tv("收入 " + U.money(inc), 14, Palette.income, true));
        detailHost.addView(sum);
        List<Models.Tx> txs = DB.txs(bookId, "date='" + selDate + "'", "time DESC, id DESC");
        if (txs.isEmpty()) {
            TextView empty = U.tv("当天暂无账单", 13, Palette.sub, false);
            empty.setPadding(U.dp(12), U.dp(12), 0, U.dp(8));
            detailHost.addView(empty);
        } else {
            for (Models.Tx t : txs) {
                detailHost.addView(TxRow.txRow(this, t));
            }
        }
    }
}
