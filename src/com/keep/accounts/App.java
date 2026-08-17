package com.keep.accounts;

import android.app.Activity;
import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import java.io.File;

public class App extends Application {

    public static final String PREFS = "keep_prefs";
    public static final String CH_BUDGET = "ch_budget";

    @Override
    public void onCreate() {
        super.onCreate();
        // 全局崩溃捕获：记录日志文件，避免崩溃后状态残留导致无法再次打开
        final Thread.UncaughtExceptionHandler def = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            try {
                File dir = new File(getFilesDir(), "logs");
                dir.mkdirs();
                U.writeFile(new File(dir, "crash_" + U.nowStamp() + ".log"),
                        e == null ? "unknown" : e.toString() + "\n" + android.util.Log.getStackTraceString(e));
            } catch (Exception ignored) {}
            if (def != null) def.uncaughtException(t, e);
            else android.os.Process.killProcess(android.os.Process.myPid());
        });

        U.ctx = this;
        boolean dark = "dark".equals(getPref("theme", "light"));
        Palette.init(dark);
        DB.init(this);
        createChannels();
        // 本地自动备份
        try { ImportExport.autoBackup(this); } catch (Exception ignored) {}
    }

    public static SharedPreferences prefs() {
        return U.ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static String getPref(String key, String def) { return prefs().getString(key, def); }
    public static int getPrefInt(String key, int def) { return prefs().getInt(key, def); }
    public static boolean getPrefBool(String key, boolean def) { return prefs().getBoolean(key, def); }
    public static void setPref(String key, String val) { prefs().edit().putString(key, val).apply(); }
    public static void setPrefInt(String key, int val) { prefs().edit().putInt(key, val).apply(); }
    public static void setPrefBool(String key, boolean val) { prefs().edit().putBoolean(key, val).apply(); }

    private void createChannels() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel(CH_BUDGET, "预算提醒", NotificationManager.IMPORTANCE_DEFAULT));
        }
    }

    /** 应用主题：light/dark */
    public static void applyTheme(Activity a) {
        String t = getPref("theme", "light");
        if ("dark".equals(t)) a.setTheme(R.style.AppTheme_Dark);
        else a.setTheme(R.style.AppTheme);
        if (Build.VERSION.SDK_INT >= 21) {
            a.getWindow().setStatusBarColor(Palette.primaryDark);
            a.getWindow().setNavigationBarColor(Palette.bg);
        }
    }
}
