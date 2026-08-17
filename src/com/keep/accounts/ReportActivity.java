package com.keep.accounts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.pdf.PdfDocument;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/** 自定义报表：区间统计、分类明细、导出 CSV/PDF/图表图片 */
public class ReportActivity extends BaseActivity {

    private String from, to;
    private List<View> chartViews = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        from = getIntent().getStringExtra("from");
        to = getIntent().getStringExtra("to");
        if (from == null) from = U.monthStart(U.currentMonth());
        if (to == null) to = U.monthEnd(U.currentMonth());
        build();
    }

    private void build() {
        setup("自定义报表", null);
        long bookId = DB.defaultBook().id;
        double exp = DB.sumExpense(bookId, from, to);
        double inc = DB.sumIncome(bookId, from, to);

        LinearLayout rangeRow = U.row(this);
        rangeRow.setPadding(U.dp(4), U.dp(2), U.dp(4), U.dp(8));
        TextView range = U.tv(from + " ~ " + to, 14, Palette.primary, true);
        range.setClickable(true);
        range.setOnClickListener(v -> {
            U.pickDate(this, from, d1 -> U.pickDate(this, to, d2 -> {
                from = d1;
                to = d2;
                rebuild();
            }));
        });
        rangeRow.addView(range, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        TextView today = U.tv("本月", 13, Palette.sub, false);
        today.setClickable(true);
        today.setOnClickListener(v -> {
            from = U.monthStart(U.currentMonth());
            to = U.monthEnd(U.currentMonth());
            rebuild();
        });
        rangeRow.addView(today);
        container.addView(rangeRow);

        LinearLayout sumCard = U.col(this);
        sumCard.setBackgroundColor(Palette.card);
        sumCard.setPadding(U.dp(16), U.dp(14), U.dp(16), U.dp(14));
        sumCard.addView(U.tv("支出 " + U.money(exp), 20, Palette.expense, true));
        sumCard.addView(U.tv("收入 " + U.money(inc), 18, Palette.income, true));
        sumCard.addView(U.tv("结余 " + U.money(inc - exp), 16, Palette.text, false));
        container.addView(sumCard);

        // 分类明细
        TextView t1 = U.tv("支出分类明细", 15, Palette.text, true);
        t1.setPadding(U.dp(2), U.dp(12), 0, U.dp(4));
        container.addView(t1);
        double[][] sums = DB.categorySums(bookId, 0, from, to);
        List<double[]> ranked = new ArrayList<>();
        for (double[] s : sums) if (s[1] > 0) ranked.add(s);
        ranked.sort((x, y) -> Double.compare(y[1], x[1]));
        if (ranked.isEmpty()) {
            TextView empty = U.tv("该区间无支出", 13, Palette.sub, false);
            empty.setPadding(U.dp(12), U.dp(8), 0, U.dp(8));
            container.addView(empty);
        } else {
            for (double[] s : ranked) {
                Models.Category cat = DB.category((long) s[0]);
                LinearLayout row = U.row(this);
                row.setPadding(U.dp(12), U.dp(6), U.dp(12), U.dp(6));
                row.addView(U.tv(cat == null ? "未分类" : cat.icon + " " + cat.name, 13, Palette.text, false),
                        new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
                double pct = exp > 0 ? s[1] / exp * 100 : 0;
                row.addView(U.tv(U.money(s[1]) + "（" + String.format("%.1f", pct) + "%）", 13, Palette.sub, false));
                container.addView(row);
            }
        }

        // 图表
        TextView t2 = U.tv("图表", 15, Palette.text, true);
        t2.setPadding(U.dp(2), U.dp(12), 0, U.dp(4));
        container.addView(t2);
        LinearLayout pieHost = U.col(this);
        pieHost.setBackgroundColor(Palette.card);
        pieHost.setPadding(U.dp(8), U.dp(8), U.dp(8), U.dp(8));
        java.util.List<String> labels = new ArrayList<>();
        java.util.List<Double> vals = new ArrayList<>();
        java.util.List<Integer> cols = new ArrayList<>();
        for (double[] s : ranked) {
            Models.Category cat = DB.category((long) s[0]);
            labels.add(cat == null ? "未分类" : cat.name);
            vals.add(s[1]);
            cols.add(cat == null ? Palette.sub : cat.color);
        }
        if (!vals.isEmpty()) {
            ChartViews.PieChartView pie = new ChartViews.PieChartView(this,
                    labels.toArray(new String[0]), toDouble(vals), toInt(cols));
            pieHost.addView(pie);
            chartViews.add(pie);
            container.addView(pieHost);
        }

        // 导出
        LinearLayout btns = U.row(this);
        TextView csv = U.tv("导出 CSV", 13, 0xFFFFFFFF, true);
        csv.setBackgroundColor(Palette.primary);
        csv.setPadding(U.dp(14), U.dp(8), U.dp(14), U.dp(8));
        csv.setClickable(true);
        csv.setOnClickListener(v -> exportCsv());
        btns.addView(csv);
        TextView pdf = U.tv("导出 PDF", 13, Palette.primary, true);
        pdf.setBackgroundColor(Palette.chipBg);
        pdf.setPadding(U.dp(14), U.dp(8), U.dp(14), U.dp(8));
        pdf.setClickable(true);
        LinearLayout.LayoutParams lpP = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lpP.leftMargin = U.dp(8);
        pdf.setLayoutParams(lpP);
        pdf.setOnClickListener(v -> exportPdf());
        btns.addView(pdf);
        TextView png = U.tv("导出图表图片", 13, Palette.primary, true);
        png.setBackgroundColor(Palette.chipBg);
        png.setPadding(U.dp(14), U.dp(8), U.dp(14), U.dp(8));
        png.setClickable(true);
        LinearLayout.LayoutParams lpN = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lpN.leftMargin = U.dp(8);
        png.setLayoutParams(lpN);
        png.setOnClickListener(v -> exportPng());
        btns.addView(png);
        container.addView(btns);
    }

    private void rebuild() {
        container.removeAllViews();
        chartViews.clear();
        build();
    }

    private double[] toDouble(java.util.List<Double> l) {
        double[] r = new double[l.size()];
        for (int i = 0; i < l.size(); i++) r[i] = l.get(i);
        return r;
    }

    private int[] toInt(java.util.List<Integer> l) {
        int[] r = new int[l.size()];
        for (int i = 0; i < l.size(); i++) r[i] = l.get(i);
        return r;
    }

    private void exportCsv() {
        String csv = DB.exportCSV(DB.defaultBook().id);
        if (csv == null) { U.toast("无数据"); return; }
        IntentCreate("text/csv", "报表_" + from + "_" + to + ".csv", csv.getBytes());
    }

    private void exportPdf() {
        try {
            PdfDocument doc = new PdfDocument();
            PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(595, 842, 1).create();
            PdfDocument.Page page = doc.startPage(info);
            Canvas canvas = page.getCanvas();
            android.graphics.Paint paint = new android.graphics.Paint();
            paint.setColor(Palette.text);
            paint.setTextSize(18);
            canvas.drawText("记账Keep Accounts 报表", 40, 60, paint);
            paint.setTextSize(13);
            canvas.drawText("区间：" + from + " ~ " + to, 40, 90, paint);
            long bookId = DB.defaultBook().id;
            double exp = DB.sumExpense(bookId, from, to);
            double inc = DB.sumIncome(bookId, from, to);
            canvas.drawText("支出：" + U.money(exp) + "   收入：" + U.money(inc) + "   结余：" + U.money(inc - exp),
                    40, 120, paint);
            canvas.drawText("— 支出分类明细 —", 40, 160, paint);
            double[][] sums = DB.categorySums(bookId, 0, from, to);
            int y = 190;
            for (double[] s : sums) {
                if (s[1] <= 0) continue;
                Models.Category cat = DB.category((long) s[0]);
                canvas.drawText((cat == null ? "未分类" : cat.name) + "    " + U.money(s[1]), 40, y, paint);
                y += 26;
                if (y > 800) break;
            }
            doc.finishPage(page);
            File f = new File(getFilesDir(), "报表_" + from + "_" + to + ".pdf");
            FileOutputStream out = new FileOutputStream(f);
            doc.writeTo(out);
            out.close();
            doc.close();
            saveToGalleryOrFiles(f, "application/pdf");
        } catch (Exception e) {
            U.toast("PDF 导出失败：" + e.getMessage());
        }
    }

    private void exportPng() {
        try {
            if (chartViews.isEmpty()) { U.toast("暂无图表"); return; }
            View v = chartViews.get(0);
            Bitmap bmp = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888);
            v.draw(new Canvas(bmp));
            File f = new File(getFilesDir(), "图表_" + from + "_" + to + ".png");
            FileOutputStream out = new FileOutputStream(f);
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
            out.close();
            saveToGalleryOrFiles(f, "image/png");
        } catch (Exception e) {
            U.toast("导出失败：" + e.getMessage());
        }
    }

    private void saveToGalleryOrFiles(File f, String mime) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                android.content.ContentValues cv = new android.content.ContentValues();
                cv.put(MediaStore.MediaColumns.DISPLAY_NAME, f.getName());
                cv.put(MediaStore.MediaColumns.MIME_TYPE, mime);
                cv.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/记账KeepAccounts");
                android.net.Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                if (uri != null) {
                    OutputStream out = getContentResolver().openOutputStream(uri);
                    FileOutputStream in = new FileOutputStream(f);
                    byte[] buf = new byte[8192];
                    int n;
                    java.io.InputStream is = new java.io.FileInputStream(f);
                    while ((n = is.read(buf)) > 0) out.write(buf, 0, n);
                    is.close();
                    out.close();
                    U.toast("已保存到 下载/记账KeepAccounts：" + f.getName());
                    return;
                }
            }
            U.toast("已生成：" + f.getAbsolutePath());
        } catch (Exception e) {
            U.toast("已生成：" + f.getAbsolutePath());
        }
    }

    private void IntentCreate(String mime, String name, byte[] data) {
        try {
            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(android.content.Intent.CATEGORY_OPENABLE);
            i.setType(mime);
            i.putExtra(android.content.Intent.EXTRA_TITLE, name);
            startActivityForResult(i, 500);
            pendingBytes = data;
        } catch (Exception e) { U.toast("导出失败"); }
    }

    private byte[] pendingBytes;

    @Override
    protected void onActivityResult(int requestCode, int resultCode, android.content.Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 500 && resultCode == RESULT_OK && data != null && data.getData() != null && pendingBytes != null) {
            try {
                OutputStream out = getContentResolver().openOutputStream(data.getData(), "w");
                out.write(pendingBytes);
                out.close();
                U.toast("导出成功");
            } catch (Exception e) { U.toast("导出失败"); }
        }
    }
}
