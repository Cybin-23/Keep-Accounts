package com.keep.accounts;

import android.content.Intent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** 统计页：周期汇总、图表、分类排行、日历入口、导出（每次全新构建） */
public class StatsPage implements Page {

    private final MainActivity a;
    private String period = "本月";
    private String customFrom = "", customTo = "";

    public StatsPage(MainActivity a) { this.a = a; }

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

    private String[] range() {
        switch (period) {
            case "本周": return U.weekRange();
            case "上月": {
                String ym = U.addMonths(U.currentMonth() + "-01", -1).substring(0, 7);
                return new String[]{U.monthStart(ym), U.monthEnd(ym)};
            }
            case "今年": return new String[]{U.currentYear() + "-01-01", U.currentYear() + "-12-31"};
            case "自定义": {
                if (customFrom.isEmpty() || customTo.isEmpty()) return new String[]{U.today(), U.today()};
                return new String[]{customFrom, customTo};
            }
            default: return new String[]{U.monthStart(U.currentMonth()), U.monthEnd(U.currentMonth())};
        }
    }

    private void pickCustomRange() {
        U.pickDate(a, customFrom.isEmpty() ? U.today() : customFrom, d1 ->
                U.pickDate(a, customTo.isEmpty() ? U.today() : customTo, d2 -> {
                    if (d1.compareTo(d2) > 0) { U.toast("开始日期不能晚于结束日期"); return; }
                    customFrom = d1;
                    customTo = d2;
                    period = "自定义";
                    a.refresh();
                }));
    }

    private void buildAll(LinearLayout inner) {
        long bookId = DB.defaultBook().id;
        String[] rng = range();
        String from = rng[0], to = rng[1];
        double exp = DB.sumExpense(bookId, from, to);
        double inc = DB.sumIncome(bookId, from, to);

        // 顶部周期导航栏（本周/本月/上月/今年/自定义）
        LinearLayout chipRow = U.row(a);
        chipRow.setPadding(0, U.dp(8), 0, U.dp(2));
        String[] periods = {"本周", "本月", "上月", "今年", "自定义"};
        for (int i = 0; i < periods.length; i++) {
            final String p = periods[i];
            TextView chip = U.chip(periods[i], p.equals(period));
            if ("自定义".equals(p)) {
                chip.setOnClickListener(v -> pickCustomRange());
            } else {
                chip.setOnClickListener(v -> { period = p; a.refresh(); });
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            lp.rightMargin = U.dp(4);
            if (i == periods.length - 1) lp.rightMargin = 0;
            chipRow.addView(chip, lp);
        }
        inner.addView(chipRow);
        // 顶部日历按钮（显示今日日期）
        LinearLayout calRow = U.row(a);
        calRow.setGravity(android.view.Gravity.END);
        String t = U.today();
        String todayText = "📅 " + Integer.parseInt(t.substring(5, 7)) + "月" + Integer.parseInt(t.substring(8, 10)) + "日";
        TextView cal = U.chip(todayText, false);
        cal.setOnClickListener(v -> a.startActivity(new Intent(a, CalendarActivity.class)));
        calRow.addView(cal);
        inner.addView(calRow);

        // 汇总
        LinearLayout sumCard = U.col(a);
        sumCard.setBackgroundColor(Palette.card);
        sumCard.setPadding(U.dp(16), U.dp(14), U.dp(16), U.dp(14));
        sumCard.addView(U.tv(from + " ~ " + to, 12, Palette.sub, false));
        LinearLayout row = U.row(a);
        row.setPadding(0, U.dp(8), 0, 0);
        LinearLayout c1 = U.col(a);
        c1.addView(U.tv("支出", 12, Palette.sub, false));
        c1.addView(U.tv(U.money(exp), 20, Palette.expense, true));
        LinearLayout c2 = U.col(a);
        c2.setPadding(U.dp(16), 0, 0, 0);
        c2.addView(U.tv("收入", 12, Palette.sub, false));
        c2.addView(U.tv(U.money(inc), 20, Palette.income, true));
        LinearLayout c3 = U.col(a);
        c3.setPadding(U.dp(16), 0, 0, 0);
        c3.addView(U.tv("结余", 12, Palette.sub, false));
        c3.addView(U.tv(U.money(inc - exp), 20, Palette.text, true));
        row.addView(c1, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        row.addView(c2, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        row.addView(c3, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        sumCard.addView(row);
        inner.addView(sumCard);

        // 环比
        if (!period.equals("今年") && !period.equals("自定义")) {
            String prevFrom, prevTo;
            if (period.equals("本周")) {
                String[] pr = prevWeek();
                prevFrom = pr[0]; prevTo = pr[1];
            } else {
                String ym = U.addMonths(from, -1).substring(0, 7);
                prevFrom = U.monthStart(ym); prevTo = U.monthEnd(ym);
            }
            double prevExp = DB.sumExpense(bookId, prevFrom, prevTo);
            String cmp = prevExp <= 0 ? "上周/上月无支出" :
                    (exp > prevExp ? "支出环比 +" + Math.round((exp - prevExp) / prevExp * 100) + "%（增多）"
                            : "支出环比 -" + Math.round((prevExp - exp) / prevExp * 100) + "%（减少）");
            TextView cmpTv = U.tv(cmp, 13, exp > prevExp && prevExp > 0 ? Palette.expense : Palette.income, false);
            cmpTv.setPadding(U.dp(2), U.dp(8), 0, 0);
            inner.addView(cmpTv);
        }

        // 分类占比饼图
        inner.addView(sectionTitle("分类占比（支出）"));
        double[][] sums = DB.categorySums(bookId, 0, from, to);
        List<String> labels = new ArrayList<>();
        List<Double> vals = new ArrayList<>();
        List<Integer> cols = new ArrayList<>();
        double total = 0;
        for (double[] s : sums) if (s[1] > 0) total += s[1];
        if (total > 0) {
            for (double[] s : sums) {
                if (s[1] <= 0) continue;
                Models.Category cat = DB.category((long) s[0]);
                labels.add(cat == null ? "未分类" : cat.icon + " " + cat.name);
                vals.add(s[1]);
                cols.add(cat == null ? Palette.sub : cat.color);
            }
            LinearLayout cardPie = U.col(a);
            cardPie.setBackgroundColor(Palette.card);
            cardPie.setPadding(U.dp(8), U.dp(8), U.dp(8), U.dp(8));
            cardPie.addView(new ChartViews.PieChartView(a,
                    labels.toArray(new String[0]), toDouble(vals), toInt(cols)));
            inner.addView(cardPie);
        } else {
            TextView empty = U.tv("本周期暂无支出数据", 13, Palette.sub, false);
            empty.setPadding(U.dp(12), U.dp(8), 0, U.dp(8));
            inner.addView(empty);
        }

        // 近 6 个月柱状图
        inner.addView(sectionTitle("近 6 个月收支"));
        double[] incM = DB.monthlySums(bookId, 6, false);
        double[] expM = DB.monthlySums(bookId, 6, true);
        String[] monthLabels = new String[6];
        String ym6 = U.currentMonth();
        for (int i = 5; i >= 0; i--) {
            monthLabels[i] = ym6.substring(5, 7) + "月";
            ym6 = U.addMonths(ym6 + "-01", -1).substring(0, 7);
        }
        LinearLayout cardBar = U.col(a);
        cardBar.setBackgroundColor(Palette.card);
        cardBar.setPadding(U.dp(8), U.dp(8), U.dp(8), U.dp(8));
        cardBar.addView(new ChartViews.GroupBarChartView(a, monthLabels, incM, expM, "收入", "支出"));
        inner.addView(cardBar);

        // 近 12 月支出折线
        inner.addView(sectionTitle("支出趋势（近 12 月）"));
        double[] exp12 = DB.monthlySums(bookId, 12, true);
        String[] m12 = new String[12];
        String ym12 = U.currentMonth();
        for (int i = 11; i >= 0; i--) {
            m12[i] = ym12.substring(5, 7) + "月";
            ym12 = U.addMonths(ym12 + "-01", -1).substring(0, 7);
        }
        LinearLayout cardLine = U.col(a);
        cardLine.setBackgroundColor(Palette.card);
        cardLine.setPadding(U.dp(8), U.dp(8), U.dp(8), U.dp(8));
        cardLine.addView(new ChartViews.LineChartView(a, m12, exp12, Palette.primary));
        inner.addView(cardLine);

        // 分类排行
        inner.addView(sectionTitle("分类排行（支出）"));
        List<double[]> ranked = new ArrayList<>();
        for (double[] s : sums) if (s[1] > 0) ranked.add(s);
        ranked.sort((x, y) -> Double.compare(y[1], x[1]));
        int shown = Math.min(8, ranked.size());
        for (int i = 0; i < shown; i++) {
            double[] s = ranked.get(i);
            Models.Category cat = DB.category((long) s[0]);
            LinearLayout rowR = U.row(a);
            rowR.setPadding(U.dp(12), U.dp(7), U.dp(12), U.dp(7));
            rowR.addView(U.tv((i + 1) + ". ", 13, Palette.sub, false));
            rowR.addView(U.tv((cat == null ? "未分类" : cat.icon + " " + cat.name), 13, Palette.text, false),
                    new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            rowR.addView(U.tv(U.money(s[1]), 13, Palette.text, true));
            inner.addView(rowR);
            LinearLayout bar = new LinearLayout(a);
            bar.setBackgroundColor(Palette.chipBg);
            View fill = new View(a);
            fill.setBackgroundColor(cat == null ? Palette.sub : cat.color);
            int w = exp > 0 ? (int) Math.max(1, Math.round(s[1] / exp * 100)) : 0;
            bar.addView(fill, new LinearLayout.LayoutParams(0, U.dp(6), w));
            View rest = new View(a);
            rest.setBackgroundColor(Palette.chipBg);
            bar.addView(rest, new LinearLayout.LayoutParams(0, U.dp(6), Math.max(0, 100 - w)));
            LinearLayout innerBar = U.col(a);
            innerBar.setPadding(U.dp(12), 0, U.dp(12), U.dp(2));
            innerBar.addView(bar);
            inner.addView(innerBar);
        }

        // 导出
        LinearLayout btns = U.row(a);
        TextView expCsv = U.tv("导出 CSV", 13, 0xFFFFFFFF, true);
        expCsv.setBackgroundColor(Palette.primary);
        expCsv.setPadding(U.dp(14), U.dp(8), U.dp(14), U.dp(8));
        expCsv.setClickable(true);
        expCsv.setOnClickListener(v -> {
            Intent it = new Intent(a, ImportExport.class);
            it.putExtra("action", "export_csv");
            a.startActivity(it);
        });
        btns.addView(expCsv);
        TextView expRpt = U.tv("报表 / PDF", 13, Palette.primary, true);
        expRpt.setBackgroundColor(Palette.chipBg);
        expRpt.setPadding(U.dp(14), U.dp(8), U.dp(14), U.dp(8));
        expRpt.setClickable(true);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp2.leftMargin = U.dp(8);
        expRpt.setLayoutParams(lp2);
        expRpt.setOnClickListener(v -> a.startActivity(new Intent(a, ReportActivity.class)));
        btns.addView(expRpt);
        inner.addView(btns);
    }

    private String[] prevWeek() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.set(java.util.Calendar.DAY_OF_WEEK, java.util.Calendar.MONDAY);
        c.add(java.util.Calendar.DAY_OF_MONTH, -7);
        String s = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(c.getTime());
        c.add(java.util.Calendar.DAY_OF_MONTH, 6);
        String e = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(c.getTime());
        return new String[]{s, e};
    }

    private LinearLayout sectionTitle(String t) {
        LinearLayout row = U.row(a);
        row.setPadding(U.dp(2), U.dp(10), U.dp(2), U.dp(4));
        row.addView(U.tv(t, 15, Palette.text, true));
        return row;
    }

    private double[] toDouble(List<Double> l) {
        double[] r = new double[l.size()];
        for (int i = 0; i < l.size(); i++) r[i] = l.get(i);
        return r;
    }

    private int[] toInt(List<Integer> l) {
        int[] r = new int[l.size()];
        for (int i = 0; i < l.size(); i++) r[i] = l.get(i);
        return r;
    }
}
