package com.keep.accounts;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 基础 Activity：统一头部（返回 + 标题）+ 内容容器 */
public abstract class BaseActivity extends Activity {

    protected LinearLayout root;
    protected LinearLayout container;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        App.applyTheme(this);
        root = U.col(this);
        root.setBackgroundColor(Palette.bg);
        setContentView(root);
    }

    /** 构建页面：标题 + 内容视图（放入垂直容器） */
    protected void setup(String title, View body) {
        LinearLayout header = U.row(this);
        header.setBackgroundColor(Palette.primary);
        header.setPadding(U.dp(4), U.dp(8), U.dp(8), U.dp(8));
        TextView back = U.tv("‹", 30, 0xFFFFFFFF, true);
        back.setPadding(U.dp(12), 0, U.dp(14), 0);
        back.setOnClickListener(v -> finish());
        header.addView(back);
        TextView t = U.tv(title, 18, 0xFFFFFFFF, true);
        header.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        root.addView(header);

        container = U.col(this);
        container.setPadding(U.dp(12), U.dp(10), U.dp(12), U.dp(20));
        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.setFillViewport(true);
        sv.addView(container, new android.widget.ScrollView.LayoutParams(
                android.widget.ScrollView.LayoutParams.MATCH_PARENT, android.widget.ScrollView.LayoutParams.WRAP_CONTENT));
        root.addView(sv, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT, 1));
        if (body != null) container.addView(body);
    }

    protected void addToContainer(View v) {
        if (container != null) container.addView(v);
    }

    protected void refresh() {}
}
