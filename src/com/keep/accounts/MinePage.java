package com.keep.accounts;

import android.content.Intent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** 我的页：顶端账本管理 + 功能入口（每次全新构建） */
public class MinePage implements Page {

    private final MainActivity a;

    public MinePage(MainActivity a) { this.a = a; }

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
        // 账本头（点击管理账本）
        LinearLayout head = U.row(a);
        head.setBackgroundColor(Palette.primary);
        head.setPadding(U.dp(16), U.dp(18), U.dp(16), U.dp(18));
        head.addView(U.tv("📒", 26, 0xFFFFFFFF, false));
        LinearLayout info = U.col(a);
        info.setPadding(U.dp(12), 0, 0, 0);
        info.addView(U.tv(book == null ? "我的账本" : book.name, 18, 0xFFFFFFFF, true));
        info.addView(U.tv(book == null ? "" : "本币 " + book.currency + " · 点击管理账本", 12, 0xCCFFFFFF, false));
        head.addView(info, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        head.addView(U.tv("›", 22, 0xCCFFFFFF, false));
        head.setClickable(true);
        head.setOnClickListener(v -> manageBooks());
        inner.addView(head);

        addItem(inner, "分类与标签（含标签管理）", "🏷️", CategoryManage.class);
        addItem(inner, "导入导出 / 备份 / 报表", "💾", ImportExport.class);
        addItem(inner, "回收站", "🗑️", RecycleBin.class);
        addItem(inner, "主题与 UI 颜色（调色盘）", "🎨", this::chooseTheme);
        addItem(inner, "关于", "ℹ️", About.class);
    }

    // ---- 账本管理（整合到顶端） ----
    private void manageBooks() {
        final List<Models.Book> books = DB.books();
        List<String> items = new ArrayList<>();
        for (Models.Book b : books) items.add(b.name + (b.isDefault ? "（默认）" : ""));
        items.add("＋ 新建账本");
        U.listDialog(a, "账本管理", items.toArray(new String[0]), w -> {
            if (w == books.size()) { addBook(); return; }
            final Models.Book b = books.get(w);
            U.listDialog(a, "账本「" + b.name + "」", new String[]{
                    b.isDefault ? "当前默认账本" : "设为默认账本", "重命名", "删除"}, w2 -> {
                if (w2 == 0 && !b.isDefault) {
                    DB.setDefaultBook(b.id);
                    U.toast("已切换默认账本");
                    a.refresh();
                } else if (w2 == 1) {
                    U.prompt(a, "新名称", b.name, s -> {
                        if (!s.isEmpty()) { DB.updateBook(b.id, s, b.note, b.currency); a.refresh(); }
                    });
                } else if (w2 == 2) {
                    if (books.size() == 1) { U.toast("至少保留一个账本"); return; }
                    U.confirm(a, "删除账本", "将删除该账本全部数据，不可恢复！", () -> {
                        DB.deleteBook(b.id);
                        a.refresh();
                    });
                }
            });
        });
    }

    private void addBook() {
        U.prompt(a, "账本名称", "", s -> {
            if (s.isEmpty()) return;
            List<Models.Rate> rates = DB.rates();
            String[] names = new String[rates.size()];
            for (int i = 0; i < rates.size(); i++) names[i] = rates.get(i).code + " " + rates.get(i).name;
            U.listDialog(a, "本币", names, w -> {
                DB.addBook(s, "", rates.get(w).code);
                U.toast("账本已创建");
                a.refresh();
            });
        });
    }

    // ---- 主题与 UI 颜色 ----
    private void chooseTheme() {
        U.listDialog(a, "主题与 UI 颜色", new String[]{"浅色", "深色", "自定义 UI 颜色（调色盘）", "恢复默认颜色"}, w -> {
            if (w == 0) {
                App.setPref("theme", "light");
                Palette.init(false);
                U.toast("已切换浅色");
                a.recreate();
            } else if (w == 1) {
                App.setPref("theme", "dark");
                Palette.init(true);
                U.toast("已切换深色");
                a.recreate();
            } else if (w == 2) {
                uiColorPicker();
            } else {
                App.setPref("ui_color", "");
                Palette.init("dark".equals(App.getPref("theme", "light")));
                U.toast("已恢复默认颜色");
                a.recreate();
            }
        });
    }

    private void uiColorPicker() {
        U.listDialog(a, "自定义 UI 颜色", new String[]{"从色板选择", "手动输入色号（RGB 或 HTML）"}, w -> {
            if (w == 0) {
                int[] preset = {0xFF009688, 0xFFE53935, 0xFF1E88E5, 0xFF43A047,
                        0xFF8E24AA, 0xFFF4511E, 0xFF3949AB, 0xFF00897B};
                String[] names = new String[preset.length];
                for (int i = 0; i < preset.length; i++) names[i] = "色板 " + (i + 1) + "（" + Palette.hex(preset[i]) + "）";
                U.listDialog(a, "选择色板颜色", names, c -> {
                    App.setPref("ui_color", Palette.hex(preset[c]));
                    Palette.applyCustomColor();
                    U.toast("UI 颜色已更新：" + Palette.hex(preset[c]));
                    a.recreate();
                });
            } else {
                U.prompt(a, "输入颜色：HTML 值（如 #FF5722）或 RGB 值（如 255,87,34）",
                        App.getPref("ui_color", ""), s -> {
                            int c = Palette.parseColor(s);
                            if (c == 0) { U.toast("颜色格式无效，请使用 #RRGGBB 或 R,G,B"); return; }
                            App.setPref("ui_color", Palette.hex(c));
                            Palette.applyCustomColor();
                            U.toast("UI 颜色已更新：" + Palette.hex(c));
                            a.recreate();
                        });
            }
        });
    }

    private void addSection(LinearLayout inner, String title) {
        TextView t = U.tv(title, 13, Palette.sub, true);
        t.setPadding(U.dp(2), U.dp(14), 0, U.dp(4));
        inner.addView(t);
    }

    private void addItem(LinearLayout inner, String title, String icon, final Class<?> cls) {
        addItem(inner, title, icon, () -> a.startActivity(new Intent(a, cls)));
    }

    private void addItem(LinearLayout inner, String title, String icon, final Runnable onClick) {
        LinearLayout row = U.row(a);
        row.setPadding(U.dp(12), U.dp(12), U.dp(12), U.dp(12));
        row.setBackgroundColor(Palette.card);
        row.setClickable(true);
        row.setOnClickListener(v -> onClick.run());
        row.addView(U.tv(icon, 15, Palette.text, false));
        row.addView(U.tv("  " + title, 14, Palette.text, false),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        row.addView(U.tv("›", 16, Palette.sub, false));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = U.dp(6);
        row.setLayoutParams(lp);
        inner.addView(row);
    }
}
