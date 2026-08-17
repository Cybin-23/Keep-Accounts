package com.keep.accounts;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/** 导入导出与本地备份（云同步已移除） */
public class ImportExport extends BaseActivity {

    private static final int REQ_EXPORT_CSV = 10;
    private static final int REQ_IMPORT_CSV = 11;
    private static final int REQ_EXPORT_JSON = 12;
    private static final int REQ_IMPORT_JSON = 13;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String action = getIntent().getStringExtra("action");
        build();
        if ("export_csv".equals(action)) exportCsv();
    }

    private void build() {
        setup("导入导出 / 本地备份", null);

        TextView hint = U.tv("数据全部保存在本机（不联网）。建议定期导出备份文件保存到其他位置。", 12, Palette.sub, false);
        hint.setPadding(U.dp(2), U.dp(2), 0, U.dp(8));
        container.addView(hint);

        addSection("导出");
        addItem("导出流水 CSV（Excel 可打开）", () -> exportCsv());
        addItem("导出备份 JSON（含全部数据）", () -> exportJson());
        addItem("导出 PDF 报表", () -> startActivity(new Intent(this, ReportActivity.class)));

        addSection("导入");
        addItem("从 CSV 导入流水", () -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            startActivityForResult(i, REQ_IMPORT_CSV);
        });
        addItem("从备份 JSON 恢复", () -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            startActivityForResult(i, REQ_IMPORT_JSON);
        });

        addSection("自动备份");
        TextView auto = U.tv(App.getPrefBool("auto_backup", false) ? "✓ 已开启：每次启动自动备份到本机（保留最近 5 份）" : "关闭", 13, Palette.text, false);
        auto.setBackgroundColor(Palette.card);
        auto.setPadding(U.dp(12), U.dp(12), U.dp(12), U.dp(12));
        auto.setClickable(true);
        auto.setOnClickListener(v -> {
            boolean on = !App.getPrefBool("auto_backup", false);
            App.setPrefBool("auto_backup", on);
            U.toast(on ? "自动备份已开启" : "自动备份已关闭");
            rebuild();
        });
        container.addView(auto);

        addSection("本机备份文件");
        File dir = new File(getFilesDir(), "backups");
        File[] files = dir.listFiles();
        if (files != null && files.length > 0) {
            for (File f : files) {
                LinearLayout rowF = U.row(this);
                rowF.setPadding(U.dp(12), U.dp(10), U.dp(12), U.dp(10));
                rowF.setBackgroundColor(Palette.card);
                rowF.addView(U.tv("🗄 " + f.getName() + "（" + (f.length() / 1024) + "KB）", 13, Palette.text, false),
                        new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
                rowF.setClickable(true);
                rowF.setOnClickListener(v -> U.confirm(this, "恢复备份", "将用该备份覆盖当前账本数据，确定？", () -> {
                    String json = U.readFile(f);
                    if (json == null) { U.toast("读取失败"); return; }
                    String msg = DB.importJSON(json, DB.defaultBook().id);
                    U.toast(msg);
                }));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = U.dp(6);
                rowF.setLayoutParams(lp);
                container.addView(rowF);
            }
        } else {
            TextView empty = U.tv("暂无备份文件（开启自动备份后每次启动生成）", 13, Palette.sub, false);
            empty.setPadding(U.dp(12), U.dp(8), 0, U.dp(8));
            container.addView(empty);
        }
    }

    private void rebuild() {
        container.removeAllViews();
        build();
    }

    private void addSection(String t) {
        TextView tv = U.tv(t, 13, Palette.sub, true);
        tv.setPadding(U.dp(2), U.dp(14), 0, U.dp(4));
        container.addView(tv);
    }

    private void addItem(String title, Runnable onClick) {
        LinearLayout row = U.row(this);
        row.setPadding(U.dp(12), U.dp(12), U.dp(12), U.dp(12));
        row.setBackgroundColor(Palette.card);
        row.setClickable(true);
        row.setOnClickListener(v -> onClick.run());
        row.addView(U.tv(title, 14, Palette.text, false),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        row.addView(U.tv("›", 16, Palette.sub, false));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = U.dp(6);
        row.setLayoutParams(lp);
        container.addView(row);
    }

    private void exportCsv() {
        String csv = DB.exportCSV(DB.defaultBook().id);
        if (csv == null || csv.isEmpty()) { U.toast("没有可导出的数据"); return; }
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("text/csv");
        i.putExtra(Intent.EXTRA_TITLE, "记账KeepAccounts_" + U.nowStamp() + ".csv");
        startActivityForResult(i, REQ_EXPORT_CSV);
        pendingExport = csv;
    }

    private void exportJson() {
        String json = DB.exportJSON(DB.defaultBook().id);
        if (json == null) { U.toast("导出失败"); return; }
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/json");
        i.putExtra(Intent.EXTRA_TITLE, "记账KeepAccounts备份_" + U.nowStamp() + ".json");
        startActivityForResult(i, REQ_EXPORT_JSON);
        pendingExport = json;
    }

    private String pendingExport;

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            if (requestCode == REQ_EXPORT_CSV || requestCode == REQ_EXPORT_JSON) {
                OutputStream out = getContentResolver().openOutputStream(uri, "w");
                if (out != null) {
                    out.write(pendingExport.getBytes("UTF-8"));
                    out.close();
                    U.toast("导出成功");
                }
            } else if (requestCode == REQ_IMPORT_CSV) {
                String content = readUri(uri);
                if (content != null) {
                    String msg = DB.importCSV(content, DB.defaultBook().id);
                    U.toast(msg);
                }
            } else if (requestCode == REQ_IMPORT_JSON) {
                String content = readUri(uri);
                if (content != null) {
                    String msg = DB.importJSON(content, DB.defaultBook().id);
                    U.toast(msg);
                }
            }
        } catch (Exception e) {
            U.toast("操作失败：" + e.getMessage());
        }
    }

    private String readUri(Uri uri) throws Exception {
        InputStream in = getContentResolver().openInputStream(uri);
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        in.close();
        return new String(out.toByteArray(), "UTF-8");
    }

    /** 应用启动时的本地自动备份 */
    public static void autoBackup(Context a) {
        try {
            if (!App.getPrefBool("auto_backup", false)) return;
            File dir = new File(a.getFilesDir(), "backups");
            dir.mkdirs();
            String json = DB.exportJSON(DB.defaultBook().id);
            if (json != null) {
                U.writeFile(new File(dir, "auto_" + U.nowStamp() + ".json"), json);
                File[] fs = dir.listFiles();
                if (fs != null && fs.length > 5) {
                    java.util.Arrays.sort(fs);
                    for (int i = 0; i < fs.length - 5; i++) fs[i].delete();
                }
            }
        } catch (Exception ignored) {}
    }
}
