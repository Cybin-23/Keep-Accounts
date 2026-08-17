package com.keep.accounts;

import android.view.View;

/** 页面接口：build 每次返回全新视图树（不缓存复用，避免 Android 14/15 视图复用崩溃） */
public interface Page {
    View build();
}
