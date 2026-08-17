package com.keep.accounts;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 主界面：底部导航 + 四个页面（每次切换全新构建视图，杜绝视图复用崩溃） */
public class MainActivity extends BaseActivity {

    private final Page[] pages = new Page[4];
    private final TextView[] navLabels = new TextView[4];
    private final LinearLayout contentHost = U.col(U.ctx);
    private int current = 0;
    private boolean initialized = false;
    private int pendingQuickKind = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        init();
        handleIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        if (intent != null && intent.hasExtra("quick_kind")) {
            pendingQuickKind = intent.getIntExtra("quick_kind", -1);
            if (initialized) openQuickAdd();
        }
    }

    private void openQuickAdd() {
        if (pendingQuickKind >= 0) {
            Intent it = new Intent(this, AddEdit.class);
            it.putExtra("kind", pendingQuickKind);
            startActivity(it);
            pendingQuickKind = -1;
        }
    }

    private void init() {
        initialized = true;
        contentHost.removeAllViews();
        contentHost.setBackgroundColor(Palette.bg);
        root.addView(contentHost, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout nav = U.row(this);
        nav.setBackgroundColor(Palette.navBg);
        nav.setPadding(0, U.dp(4), 0, U.dp(4));
        String[][] tabs = {{"🏠", "首页"}, {"📊", "统计"}, {"👛", "账户"}, {"👤", "我的"}};
        for (int i = 0; i < 4; i++) {
            final int tab = i;
            TextView tv = U.tv(tabs[i][0] + "\n" + tabs[i][1], 12, Palette.navText, false);
            tv.setGravity(Gravity.CENTER);
            tv.setLineSpacing(0, 0.9f);
            tv.setMinHeight(U.dp(50));
            tv.setPadding(0, U.dp(4), 0, U.dp(4));
            tv.setClickable(true);
            tv.setFocusable(true);
            tv.setOnClickListener(v -> switchTab(tab));
            navLabels[i] = tv;
            nav.addView(tv, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        }
        root.addView(nav, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        switchTab(0);
    }

    private Page createPage(int i) {
        switch (i) {
            case 0: return new HomePage(this);
            case 1: return new StatsPage(this);
            case 2: return new AccountsPage(this);
            default: return new MinePage(this);
        }
    }

    public void switchTab(int i) {
        current = i;
        if (pages[i] == null) pages[i] = createPage(i);
        showCurrent();
    }

    private void showCurrent() {
        contentHost.removeAllViews();
        contentHost.addView(pages[current].build(), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
        for (int j = 0; j < 4; j++) {
            navLabels[j].setTextColor(j == current ? Palette.navActive : Palette.navText);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (initialized) showCurrent();
    }

    @Override
    public void refresh() {
        if (initialized) showCurrent();
    }
}
