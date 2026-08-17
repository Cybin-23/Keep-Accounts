package com.keep.accounts;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/** 快速记账桌面小组件 */
public class QuickAddWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context c, AppWidgetManager mgr, int[] ids) {
        for (int id : ids) {
            RemoteViews views = new RemoteViews(c.getPackageName(), R.layout.widget_quickadd);
            views.setOnClickPendingIntent(R.id.widget_btn_add,
                    open(c, -1, 100));
            views.setOnClickPendingIntent(R.id.widget_btn_income,
                    open(c, 1, 101));
            views.setOnClickPendingIntent(R.id.widget_btn_expense,
                    open(c, 0, 102));
            mgr.updateAppWidget(id, views);
        }
    }

    private PendingIntent open(Context c, int kind, int rc) {
        Intent i = new Intent(c, MainActivity.class);
        i.putExtra("quick_kind", kind);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(c, rc, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
