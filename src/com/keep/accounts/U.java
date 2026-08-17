package com.keep.accounts;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Space;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** 全局工具 */
public final class U {
    public static Context ctx;
    private static final DecimalFormat MONEY = new DecimalFormat("#,##0.00");
    private static final SimpleDateFormat SDF_DATE = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
    private static final SimpleDateFormat SDF_TIME = new SimpleDateFormat("HH:mm", Locale.US);
    private static final SimpleDateFormat SDF_DT = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
    private static final SimpleDateFormat SDF_TS = new SimpleDateFormat("yyyyMMddHHmmss", Locale.US);

    public static int dp(int v) { return Math.round(ctx.getResources().getDisplayMetrics().density * v); }
    public static int sp(int v) { return Math.round(ctx.getResources().getDisplayMetrics().scaledDensity * v); }

    // ---------- 日期 ----------
    public static String today() { return SDF_DATE.format(new Date()); }
    public static String nowTime() { return SDF_TIME.format(new Date()); }
    public static String nowStamp() { return SDF_TS.format(new Date()); }
    public static String fmtDate(Date d) { return SDF_DATE.format(d); }
    public static String fmtDT(long millis) { return SDF_DT.format(new Date(millis)); }
    public static String fmtDT(Date d) { return SDF_DT.format(d); }
    public static long parseDT(String s) {
        try { return SDF_DT.parse(s).getTime(); } catch (Exception e) { return 0; }
    }
    public static long parseD(String s) {
        try { return SDF_DATE.parse(s).getTime(); } catch (Exception e) { return 0; }
    }

    public static String addDays(String date, int n) {
        try {
            Calendar c = Calendar.getInstance();
            c.setTime(SDF_DATE.parse(date));
            c.add(Calendar.DAY_OF_MONTH, n);
            return SDF_DATE.format(c.getTime());
        } catch (Exception e) { return date; }
    }

    public static String addMonths(String date, int n) {
        try {
            Calendar c = Calendar.getInstance();
            c.setTime(SDF_DATE.parse(date));
            c.add(Calendar.MONTH, n);
            return SDF_DATE.format(c.getTime());
        } catch (Exception e) { return date; }
    }

    public static String currentMonth() { return today().substring(0, 7); }
    public static String monthStart(String ym) { return ym + "-01"; }
    public static String monthEnd(String ym) {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.YEAR, Integer.parseInt(ym.substring(0, 4)));
        c.set(Calendar.MONTH, Integer.parseInt(ym.substring(5, 7)) - 1);
        c.set(Calendar.DAY_OF_MONTH, 1);
        c.add(Calendar.MONTH, 1);
        c.add(Calendar.DAY_OF_MONTH, -1);
        return SDF_DATE.format(c.getTime());
    }

    /** 本周(周一~周日) */
    public static String[] weekRange() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        String start = SDF_DATE.format(c.getTime());
        c.add(Calendar.DAY_OF_MONTH, 6);
        return new String[]{start, SDF_DATE.format(c.getTime())};
    }
    public static String currentYear() { return today().substring(0, 4); }

    // ---------- 金额 ----------
    public static String money(double v) { return MONEY.format(v); }
    public static String curSymbol(String code) {
        if (code == null) return "";
        switch (code.toUpperCase(Locale.US)) {
            case "CNY": return "¥"; case "USD": return "$"; case "EUR": return "€";
            case "JPY": return "¥"; case "HKD": return "HK$"; case "GBP": return "£";
            case "KRW": return "₩"; case "TWD": return "NT$"; case "AUD": return "A$";
            case "CAD": return "C$"; case "SGD": return "S$"; case "THB": return "฿";
            case "RUB": return "₽"; case "INR": return "₹"; default: return code + " ";
        }
    }
    public static String amount(double v, String code) { return curSymbol(code) + money(v); }

    // ---------- UI ----------
    public static void toast(String msg) {
        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show();
    }

    public static TextView tv(String s, int spSize, int color, boolean bold) {
        TextView t = new TextView(ctx);
        t.setText(s);
        t.setTextSize(spSize);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    public static TextView tvG(int spSize, int color, boolean bold) {
        TextView t = new TextView(ctx);
        t.setTextSize(spSize);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    public static LinearLayout col(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static Space space(int h) {
        Space s = new Space(ctx);
        s.setLayoutParams(new LinearLayout.LayoutParams(1, dp(h)));
        return s;
    }

    public static View divider() {
        View v = new View(ctx);
        v.setBackgroundColor(Palette.divider);
        v.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1));
        return v;
    }

    public static EditText et(String hint) {
        EditText e = new EditText(ctx);
        e.setHint(hint);
        e.setTextSize(16);
        e.setTextColor(Palette.text);
        e.setHintTextColor(Palette.sub);
        e.setSingleLine(true);
        return e;
    }

    /** 点击行：标题 + 值 + 箭头 */
    public static LinearLayout clickRow(String title, final Runnable onClick) {
        LinearLayout l = row(ctx);
        l.setPadding(dp(16), dp(14), dp(16), dp(14));
        l.setBackgroundColor(Palette.card);
        l.setClickable(true);
        l.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (onClick != null) onClick.run(); }
        });
        l.addView(tv(title, 16, Palette.text, false),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        l.addView(tv("›", 20, Palette.sub, false));
        return l;
    }

    /** 加大版选项按钮（chip）：统一字号与点击区域 */
    public static TextView chip(String text, boolean selected) {
        TextView c = new TextView(ctx);
        c.setText(text);
        c.setTextSize(15);
        c.setGravity(Gravity.CENTER);
        c.setMinHeight(dp(42));
        c.setTextColor(selected ? 0xFFFFFFFF : Palette.sub);
        c.setTypeface(selected ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        c.setBackgroundColor(selected ? Palette.primary : Palette.chipBg);
        c.setPadding(dp(12), dp(6), dp(12), dp(6));
        c.setClickable(true);
        return c;
    }

    public static void confirm(Activity a, String title, String msg, final Runnable ok) {
        new AlertDialog.Builder(a)
                .setTitle(title)
                .setMessage(msg)
                .setPositiveButton("确定", (d, w) -> { if (ok != null) ok.run(); })
                .setNegativeButton("取消", null)
                .show();
    }

    public static void prompt(Activity a, String title, String initial, final Cb1<String> cb) {
        final EditText et = new EditText(a);
        et.setText(initial == null ? "" : initial);
        et.setSingleLine(true);
        int pad = dp(20);
        et.setPadding(pad, pad, pad, pad);
        new AlertDialog.Builder(a).setTitle(title).setView(et)
                .setPositiveButton("确定", (d, w) -> { if (cb != null) cb.run(et.getText().toString().trim()); })
                .setNegativeButton("取消", null).show();
    }

    public static void promptNum(Activity a, String title, String initial, final Cb1<String> cb) {
        final EditText et = new EditText(a);
        et.setText(initial == null ? "" : initial);
        et.setSingleLine(true);
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        int pad = dp(20);
        et.setPadding(pad, pad, pad, pad);
        new AlertDialog.Builder(a).setTitle(title).setView(et)
                .setPositiveButton("确定", (d, w) -> { if (cb != null) cb.run(et.getText().toString().trim()); })
                .setNegativeButton("取消", null).show();
    }

    public static void pickDate(Activity a, String initial, final Cb1<String> cb) {
        Calendar c = Calendar.getInstance();
        if (initial != null && initial.length() >= 10) {
            try { c.setTime(SDF_DATE.parse(initial)); } catch (Exception ignored) {}
        }
        new DatePickerDialog(a, (DatePicker v, int y, int m, int d) -> {
            String s = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d);
            if (cb != null) cb.run(s);
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    public static void pickTime(Activity a, String initial, final Cb1<String> cb) {
        Calendar c = Calendar.getInstance();
        if (initial != null && initial.length() >= 5) {
            try { c.setTime(SDF_TIME.parse(initial)); } catch (Exception ignored) {}
        }
        new TimePickerDialog(a, (TimePicker v, int h, int m) -> {
            if (cb != null) cb.run(String.format(Locale.US, "%02d:%02d", h, m));
        }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show();
    }

    public static void listDialog(Activity a, String title, String[] items, final Cb1<Integer> cb) {
        new AlertDialog.Builder(a).setTitle(title)
                .setItems(items, (d, w) -> { if (cb != null) cb.run(w); })
                .setNegativeButton("取消", null)
                .show();
    }

    public interface Cb1<T> { void run(T v); }

    // ---------- 文件 ----------
    public static String readFile(File f) {
        try {
            FileInputStream in = new FileInputStream(f);
            byte[] buf = new byte[(int) f.length()];
            int off = 0, n;
            while (off < buf.length && (n = in.read(buf, off, buf.length - off)) > 0) off += n;
            in.close();
            return new String(buf, "UTF-8");
        } catch (Exception e) { return null; }
    }

    public static boolean writeFile(File f, String content) {
        try {
            FileOutputStream out = new FileOutputStream(f);
            out.write(content.getBytes("UTF-8"));
            out.close();
            return true;
        } catch (Exception e) { return false; }
    }

    // ---------- CSV ----------
    public static String csvEscape(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    /** 解析一行 CSV（支持引号） */
    public static String[] csvSplit(String line) {
        java.util.List<String> out = new java.util.ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQ = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQ) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') { cur.append('"'); i++; }
                    else inQ = false;
                } else cur.append(c);
            } else if (c == '"') inQ = true;
            else if (c == ',') { out.add(cur.toString()); cur.setLength(0); }
            else cur.append(c);
        }
        out.add(cur.toString());
        return out.toArray(new String[0]);
    }

    public static void openFile(Activity a, File f) {
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(Uri.fromFile(f), "*/*");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try { a.startActivity(i); } catch (Exception e) { toast("没有可打开该文件的程序"); }
    }

    private U() {}
}
