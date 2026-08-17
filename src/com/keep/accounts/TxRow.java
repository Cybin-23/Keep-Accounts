package com.keep.accounts;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 通用行视图：交易行、账户行 */
public final class TxRow {

    public static String kindIcon(int kind) {
        switch (kind) {
            case 0: return "💸";
            case 1: return "💰";
            case 2: return "⇄";
            case 3: return "↩️";
            case 4: return "⚙️";
            default: return "•";
        }
    }

    /** 交易行 */
    public static LinearLayout txRow(final Activity a, final Models.Tx t) {
        LinearLayout row = U.row(a);
        row.setPadding(U.dp(12), U.dp(9), U.dp(12), U.dp(9));
        row.setBackgroundColor(Palette.card);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = U.dp(6);
        row.setLayoutParams(lp);
        row.setClickable(true);
        row.setOnClickListener(v -> {
            Intent i = new Intent(a, AddEdit.class);
            i.putExtra("tx_id", t.id);
            a.startActivity(i);
        });

        String icon = "•";
        if (t.categoryId > 0) {
            Models.Category cat = DB.category(t.categoryId);
            if (cat != null && cat.icon != null && !cat.icon.isEmpty()) icon = cat.icon;
        }
        if (icon.equals("•")) icon = kindIcon(t.kind);

        TextView iconTv = U.tv(icon, 20, Palette.text, false);
        iconTv.setBackgroundColor(Palette.chipBg);
        iconTv.setPadding(U.dp(10), U.dp(8), U.dp(10), U.dp(8));
        row.addView(iconTv);

        LinearLayout mid = U.col(a);
        mid.setPadding(U.dp(12), 0, U.dp(6), 0);
        String title = DB.categoryName(t.categoryId);
        if (title.isEmpty()) title = DB.kindName(t.kind);
        if (t.kind == 2) {
            Models.Account f = DB.account(t.accountId);
            Models.Account to = t.toAccountId > 0 ? DB.account(t.toAccountId) : null;
            title = (f == null ? "?" : f.name) + " → " + (to == null ? "转给其他人" : to.name);
        }
        TextView t1 = U.tv(title, 15, Palette.text, false);
        mid.addView(t1);
        Models.Account acc = DB.account(t.accountId);
        String sub = (acc == null ? "" : acc.name) + "  " + t.date + " " + t.time;
        if (t.note != null && !t.note.isEmpty()) sub = t.note + "  " + sub;
        if (t.kind == 2 && t.toNote != null && !t.toNote.isEmpty()) sub = sub + "  [转入:" + t.toNote + "]";
        TextView t2 = U.tv(sub, 12, Palette.sub, false);
        t2.setPadding(0, U.dp(2), 0, 0);
        mid.addView(t2);
        row.addView(mid, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        String sign = "";
        int color = Palette.text;
        switch (t.kind) {
            case 0: sign = "-"; color = Palette.expense; break;
            case 1: sign = "+"; color = Palette.income; break;
            case 2: sign = ""; color = Palette.sub; break;
            case 3: sign = "+"; color = Palette.income; break;
            case 4: sign = "±"; color = Palette.sub; break;
        }
        LinearLayout right = U.col(a);
        right.setGravity(android.view.Gravity.END);
        TextView t3 = U.tv(sign + U.amount(t.amount, t.currency), 15, color, true);
        right.addView(t3);
        if (t.status == 3) {
            TextView t4 = U.tv("✓ 已对账", 11, Palette.accent, false);
            t4.setPadding(0, U.dp(2), 0, 0);
            right.addView(t4);
        }
        row.addView(right);

        row.setOnLongClickListener(v -> {
            txMenu(a, t);
            return true;
        });
        return row;
    }

    private static void refreshUi(Activity a) {
        if (a instanceof BaseActivity) ((BaseActivity) a).refresh();
    }

    private static void txMenu(final Activity a, final Models.Tx t) {
        final String[] items;
        if (t.status == 2) {
            items = new String[]{"恢复", "彻底删除"};
        } else {
            items = new String[]{"编辑", "对账/取消对账", "删除（回收站）"};
        }
        U.listDialog(a, "交易操作", items, which -> {
            switch (which) {
                case 0:
                    if (t.status == 2) {
                        DB.restoreTx(t.id);
                        U.toast("已恢复");
                    } else {
                        Intent i = new Intent(a, AddEdit.class);
                        i.putExtra("tx_id", t.id);
                        a.startActivity(i);
                    }
                    break;
                case 1:
                    if (t.status == 2) {
                        DB.purgeTx(t.id);
                        U.toast("已删除");
                    } else {
                        DB.setTxStatus(t.id, t.status == 3 ? 0 : 3);
                        U.toast(t.status == 3 ? "已取消对账" : "已标记对账");
                    }
                    break;
                case 2:
                    DB.deleteTx(t.id);
                    U.toast("已移入回收站");
                    break;
            }
            refreshUi(a);
        });
    }

    /** 账户行 */
    public static LinearLayout accountRow(final Activity a, final Models.Account acc) {
        LinearLayout row = U.row(a);
        row.setPadding(U.dp(12), U.dp(10), U.dp(12), U.dp(10));
        row.setBackgroundColor(Palette.card);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = U.dp(6);
        row.setLayoutParams(lp);
        row.setClickable(true);
        row.setOnClickListener(v -> {
            Intent i = new Intent(a, AccountEdit.class);
            i.putExtra("account_id", acc.id);
            a.startActivity(i);
        });

        String icon = acc.icon == null || acc.icon.isEmpty() ? "🏦" : acc.icon;
        TextView iconTv = U.tv(icon, 18, Palette.text, false);
        iconTv.setBackgroundColor(acc.color);
        iconTv.setPadding(U.dp(10), U.dp(8), U.dp(10), U.dp(8));
        row.addView(iconTv);

        LinearLayout mid = U.col(a);
        mid.setPadding(U.dp(12), 0, U.dp(6), 0);
        mid.addView(U.tv(acc.name, 15, Palette.text, false));
        String sub = DB.typeName(acc.type) + " · " + acc.currency;
        if (acc.type == 2 && acc.creditLimit > 0) sub += " 额度 " + U.money(acc.creditLimit);
        TextView t2 = U.tv(sub, 12, Palette.sub, false);
        t2.setPadding(0, U.dp(2), 0, 0);
        mid.addView(t2);
        row.addView(mid, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        double show = acc.balance;
        int color = Palette.text;
        if (acc.type == 2) { show = -acc.balance; color = Palette.expense; }
        else if (show < 0) color = Palette.expense;
        TextView t3 = U.tv(U.amount(show, acc.currency), 15, color, true);
        row.addView(t3);

        row.setOnLongClickListener(v -> {
            U.listDialog(a, "账户操作", new String[]{"转账", "编辑", "隐藏/显示", "归档", "彻底删除"}, w -> {
                if (w == 0) {
                    Intent i = new Intent(a, AddEdit.class);
                    i.putExtra("kind", 2);
                    i.putExtra("account_id", acc.id);
                    a.startActivity(i);
                } else if (w == 1) {
                    Intent i = new Intent(a, AccountEdit.class);
                    i.putExtra("account_id", acc.id);
                    a.startActivity(i);
                } else if (w == 2) {
                    acc.hidden = !acc.hidden;
                    DB.updateAccount(acc);
                    refreshUi(a);
                } else if (w == 3) {
                    DB.archiveAccount(acc.id);
                    U.toast("已归档");
                    refreshUi(a);
                } else if (w == 4) {
                    U.confirm(a, "彻底删除", "将删除账户及其全部交易记录，不可恢复！", () -> {
                        DB.purgeAccount(acc.id);
                        U.toast("已删除");
                        refreshUi(a);
                    });
                }
            });
            return true;
        });
        return row;
    }

    private TxRow() {}
}
