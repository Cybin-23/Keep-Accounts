package com.keep.accounts;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** 回收站：恢复或彻底删除 */
public class RecycleBin extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        build();
    }

    private void build() {
        setup("回收站", null);
        long bookId = DB.defaultBook().id;
        List<Models.Tx> list = DB.recycleTxs(bookId);
        if (list.isEmpty()) {
            TextView empty = U.tv("回收站是空的", 13, Palette.sub, false);
            empty.setPadding(U.dp(12), U.dp(16), 0, U.dp(8));
            container.addView(empty);
            return;
        }
        TextView clear = U.tv("清空回收站", 14, Palette.expense, true);
        clear.setGravity(android.view.Gravity.CENTER);
        clear.setBackgroundColor(Palette.card);
        clear.setPadding(0, U.dp(12), 0, U.dp(12));
        clear.setClickable(true);
        clear.setOnClickListener(v -> U.confirm(this, "清空回收站", "彻底删除全部回收站记录，不可恢复！", () -> {
            for (Models.Tx t : list) DB.purgeTx(t.id);
            rebuild();
        }));
        container.addView(clear);
        for (final Models.Tx t : list) {
            LinearLayout row = U.row(this);
            row.setPadding(U.dp(12), U.dp(10), U.dp(12), U.dp(10));
            row.setBackgroundColor(Palette.card);
            LinearLayout mid = U.col(this);
            mid.addView(U.tv(DB.kindName(t.kind) + " " + U.amount(t.amount, t.currency), 14, Palette.text, true));
            String sub = (t.note == null || t.note.isEmpty() ? "" : t.note + " · ") + t.date;
            TextView subTv = U.tv(sub, 12, Palette.sub, false);
            subTv.setPadding(0, U.dp(2), 0, 0);
            mid.addView(subTv);
            row.addView(mid, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            TextView restore = U.tv("恢复", 13, 0xFFFFFFFF, true);
            restore.setBackgroundColor(Palette.primary);
            restore.setPadding(U.dp(12), U.dp(6), U.dp(12), U.dp(6));
            restore.setClickable(true);
            restore.setOnClickListener(v -> {
                DB.restoreTx(t.id);
                U.toast("已恢复");
                rebuild();
            });
            row.addView(restore);
            TextView purge = U.tv("删除", 13, Palette.expense, true);
            purge.setBackgroundColor(Palette.chipBg);
            purge.setPadding(U.dp(12), U.dp(6), U.dp(12), U.dp(6));
            purge.setClickable(true);
            LinearLayout.LayoutParams lpP = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lpP.leftMargin = U.dp(8);
            purge.setLayoutParams(lpP);
            purge.setOnClickListener(v -> {
                DB.purgeTx(t.id);
                rebuild();
            });
            row.addView(purge);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = U.dp(6);
            row.setLayoutParams(lp);
            container.addView(row);
        }
    }

    private void rebuild() {
        container.removeAllViews();
        build();
    }
}
