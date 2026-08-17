package com.keep.accounts;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** 储蓄目标 */
public class Goals extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        build();
    }

    private void build() {
        setup("储蓄目标", null);
        TextView add = U.tv("＋ 新建目标", 14, 0xFFFFFFFF, true);
        add.setGravity(android.view.Gravity.CENTER);
        add.setBackgroundColor(Palette.primary);
        add.setPadding(0, U.dp(12), 0, U.dp(12));
        add.setClickable(true);
        add.setOnClickListener(v -> addGoal());
        container.addView(add);
        rebuild();
    }

    private void rebuild() {
        container.removeViews(1, container.getChildCount() - 1);
        long bookId = DB.defaultBook().id;
        List<Models.Goal> list = DB.goals(bookId);
        if (list.isEmpty()) {
            TextView empty = U.tv("暂无目标，点击上方新建", 13, Palette.sub, false);
            empty.setPadding(U.dp(12), U.dp(16), 0, U.dp(8));
            container.addView(empty);
            return;
        }
        for (final Models.Goal g : list) {
            LinearLayout card = U.col(this);
            card.setBackgroundColor(Palette.card);
            card.setPadding(U.dp(12), U.dp(10), U.dp(12), U.dp(10));
            card.setClickable(true);
            card.setOnClickListener(v -> goalMenu(g));
            LinearLayout row = U.row(this);
            row.addView(U.tv("🏆 " + g.name + (g.done ? "（已完成）" : ""), 15,
                    g.done ? Palette.sub : Palette.text, true),
                    new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            row.addView(U.tv(U.money(g.saved) + " / " + U.money(g.target), 14, Palette.text, false));
            card.addView(row);
            int pct = g.target > 0 ? (int) Math.min(100, Math.round(g.saved / g.target * 100)) : 0;
            LinearLayout bar = new LinearLayout(this);
            bar.setBackgroundColor(Palette.chipBg);
            View fill = new View(this);
            fill.setBackgroundColor(g.done ? Palette.income : g.color);
            bar.addView(fill, new LinearLayout.LayoutParams(0, U.dp(8), Math.max(1, pct)));
            View rest = new View(this);
            rest.setBackgroundColor(Palette.chipBg);
            bar.addView(rest, new LinearLayout.LayoutParams(0, U.dp(8), Math.max(0, 100 - pct)));
            LinearLayout inner = U.col(this);
            inner.setPadding(0, U.dp(6), 0, 0);
            inner.addView(bar);
            card.addView(inner);
            TextView sub = U.tv("进度 " + pct + "%", 12, Palette.sub, false);
            sub.setPadding(0, U.dp(4), 0, 0);
            card.addView(sub);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = U.dp(8);
            card.setLayoutParams(lp);
            container.addView(card);
        }
    }

    private void goalMenu(final Models.Goal g) {
        U.listDialog(this, "目标「" + g.name + "」", new String[]{"存入金额", "编辑", g.done ? "标记进行中" : "标记完成", "删除"}, w -> {
            if (w == 0) {
                U.promptNum(this, "存入金额（减少输入负数）", "0", s -> {
                    try {
                        g.saved += Double.parseDouble(s);
                        if (g.saved < 0) g.saved = 0;
                        if (g.saved >= g.target && g.target > 0) g.done = true;
                        DB.updateGoal(g);
                        U.toast("已更新");
                        rebuild();
                    } catch (Exception e) { U.toast("金额无效"); }
                });
            } else if (w == 1) {
                U.prompt(this, "目标名称", g.name, name -> {
                    if (name.isEmpty()) return;
                    g.name = name;
                    U.promptNum(this, "目标金额", String.valueOf(g.target), amt -> {
                        try {
                            g.target = Double.parseDouble(amt);
                            DB.updateGoal(g);
                            rebuild();
                        } catch (Exception e) { U.toast("金额无效"); }
                    });
                });
            } else if (w == 2) {
                g.done = !g.done;
                DB.updateGoal(g);
                rebuild();
            } else {
                U.confirm(this, "删除目标", "删除「" + g.name + "」？", () -> { DB.deleteGoal(g.id); rebuild(); });
            }
        });
    }

    private void addGoal() {
        U.prompt(this, "目标名称（如：去日本旅行）", "", name -> {
            if (name.isEmpty()) return;
            U.promptNum(this, "目标金额", "10000", amt -> {
                try {
                    Models.Goal g = new Models.Goal();
                    g.bookId = DB.defaultBook().id;
                    g.name = name;
                    g.target = Double.parseDouble(amt);
                    g.color = Palette.catColor(System.currentTimeMillis());
                    DB.addGoal(g);
                    U.toast("目标已创建");
                    rebuild();
                } catch (Exception e) { U.toast("金额无效"); }
            });
        });
    }
}
