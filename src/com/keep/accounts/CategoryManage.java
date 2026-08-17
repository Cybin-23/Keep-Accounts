package com.keep.accounts;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** 分类与标签管理：支出分类 / 收入分类 / 标签 三页合一 */
public class CategoryManage extends BaseActivity {

    private int mode = 0; // 0支出分类 1收入分类 2标签
    private LinearLayout listHost;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        build();
    }

    private void build() {
        setup("分类与标签管理", null);
        LinearLayout tabs = U.row(this);
        String[] names = {"支出分类", "收入分类", "标签"};
        for (int i = 0; i < 3; i++) {
            final int m = i;
            TextView chip = U.chip(names[i], m == mode);
            chip.setOnClickListener(v -> { mode = m; rebuild(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            lp.rightMargin = U.dp(6);
            if (i == 2) lp.rightMargin = 0;
            tabs.addView(chip, lp);
        }
        TextView add = U.tv("＋ 新增", 13, 0xFFFFFFFF, true);
        add.setBackgroundColor(Palette.primary);
        add.setPadding(U.dp(14), U.dp(6), U.dp(14), U.dp(6));
        add.setClickable(true);
        add.setOnClickListener(v -> addItem());
        LinearLayout.LayoutParams lpAdd = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lpAdd.leftMargin = U.dp(8);
        add.setLayoutParams(lpAdd);
        tabs.addView(add);
        container.addView(tabs);

        TextView hint = U.tv("提示：长按分类可删除；分类支持重命名/图标/颜色/子分类", 12, Palette.sub, false);
        hint.setPadding(U.dp(2), U.dp(6), 0, U.dp(2));
        container.addView(hint);

        listHost = U.col(this);
        container.addView(listHost);
        rebuild();
    }

    private void rebuild() {
        listHost.removeAllViews();
        long bookId = DB.defaultBook().id;
        if (mode == 2) {
            // ---- 标签 ----
            List<Models.Tag> tags = DB.tags(bookId);
            if (tags.isEmpty()) {
                emptyView("暂无标签，点击右上角新增");
                return;
            }
            for (final Models.Tag t : tags) {
                LinearLayout row = U.row(this);
                row.setPadding(U.dp(12), U.dp(10), U.dp(12), U.dp(10));
                row.setBackgroundColor(Palette.card);
                row.setClickable(true);
                row.setOnClickListener(v -> {
                    U.listDialog(this, "标签「" + t.name + "」", new String[]{"重命名", "改颜色", "删除"}, w -> {
                        if (w == 0) {
                            U.prompt(this, "新名称", t.name, s -> { DB.updateTag(t.id, s, t.color); rebuild(); });
                        } else if (w == 1) {
                            colorPicker(c -> { DB.updateTag(t.id, t.name, Palette.CAT_COLORS[c]); rebuild(); });
                        } else {
                            U.confirm(this, "删除标签", "确定删除「" + t.name + "」？", () -> { DB.deleteTag(t.id); rebuild(); });
                        }
                    });
                });
                TextView dot = new TextView(this);
                dot.setBackgroundColor(t.color);
                dot.setText("  ");
                row.addView(dot);
                row.addView(U.tv("  " + t.name, 15, Palette.text, false),
                        new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
                row.addView(U.tv("›", 16, Palette.sub, false));
                listHost.addView(row);
            }
            return;
        }
        // ---- 分类 ----
        List<Models.Category> cats = DB.categories(bookId, mode);
        if (cats.isEmpty()) {
            emptyView("暂无分类，点击右上角新增");
            return;
        }
        for (final Models.Category cat : cats) {
            LinearLayout row = U.row(this);
            row.setPadding(U.dp(12), U.dp(10), U.dp(12), U.dp(10));
            row.setBackgroundColor(Palette.card);
            row.setClickable(true);
            row.setOnClickListener(v -> editCategory(cat));
            row.setOnLongClickListener(v -> {
                U.confirm(this, "删除分类", "删除「" + cat.name + "」及其关联交易，确定？", () -> {
                    DB.deleteCategory(cat.id);
                    rebuild();
                });
                return true;
            });
            TextView iconTv = U.tv(cat.icon, 18, Palette.text, false);
            iconTv.setBackgroundColor(cat.color);
            iconTv.setPadding(U.dp(10), U.dp(8), U.dp(10), U.dp(8));
            row.addView(iconTv);
            row.addView(U.tv("  " + cat.name, 15, Palette.text, false),
                    new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            if (cat.parentId > 0) row.addView(U.tv("子分类", 11, Palette.sub, false));
            row.addView(U.tv("›", 16, Palette.sub, false));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = U.dp(6);
            row.setLayoutParams(lp);
            listHost.addView(row);
        }
    }

    private void emptyView(String msg) {
        TextView empty = U.tv(msg, 13, Palette.sub, false);
        empty.setPadding(U.dp(12), U.dp(16), 0, U.dp(8));
        listHost.addView(empty);
    }

    private void addItem() {
        long bookId = DB.defaultBook().id;
        if (mode == 2) {
            U.prompt(this, "新增标签名称", "", name -> {
                if (name.isEmpty()) return;
                DB.addTag(bookId, name, Palette.catColor(System.currentTimeMillis()));
                rebuild();
            });
            return;
        }
        U.prompt(this, "分类名称", "", name -> {
            if (name.isEmpty()) return;
            Models.Category cat = new Models.Category();
            cat.bookId = bookId;
            cat.kind = mode;
            cat.name = name;
            cat.icon = "🏷️";
            cat.color = Palette.catColor(System.currentTimeMillis());
            cat.sort = DB.categories(bookId, mode).size();
            DB.addCategory(cat);
            rebuild();
        });
    }

    private void editCategory(final Models.Category cat) {
        U.listDialog(this, "分类「" + cat.name + "」", new String[]{"重命名", "设置图标", "设置颜色", "设为子分类"}, w -> {
            if (w == 0) {
                U.prompt(this, "新名称", cat.name, s -> {
                    cat.name = s;
                    DB.updateCategory(cat);
                    rebuild();
                });
            } else if (w == 1) {
                U.prompt(this, "图标（输入 emoji，如 🍜🚌🛒）", cat.icon, s -> {
                    cat.icon = s.isEmpty() ? "🏷️" : s;
                    DB.updateCategory(cat);
                    rebuild();
                });
            } else if (w == 2) {
                colorPicker(c -> {
                    cat.color = Palette.CAT_COLORS[c];
                    DB.updateCategory(cat);
                    rebuild();
                });
            } else {
                List<Models.Category> parents = DB.categories(cat.bookId, mode);
                String[] names = new String[parents.size()];
                final long[] ids = new long[parents.size()];
                for (int i = 0; i < parents.size(); i++) { names[i] = parents.get(i).name; ids[i] = parents.get(i).id; }
                U.listDialog(this, "选择父分类", names, c -> {
                    if (ids[c] == cat.id) { U.toast("不能作为自己的子分类"); return; }
                    cat.parentId = ids[c];
                    DB.updateCategory(cat);
                    rebuild();
                });
            }
        });
    }

    private void colorPicker(final U.Cb1<Integer> cb) {
        String[] colors = new String[Palette.CAT_COLORS.length];
        for (int i = 0; i < colors.length; i++) colors[i] = "颜色 " + (i + 1);
        U.listDialog(this, "选择颜色", colors, c -> cb.run(c));
    }
}
