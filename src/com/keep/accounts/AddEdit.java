package com.keep.accounts;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** 记一笔：收入/支出/转账/退款/调整，支持附件；记账自动更新账户余额 */
public class AddEdit extends BaseActivity {

    private Models.Tx editTx;
    private long bookId;
    private int kind;
    private long accountId, toAccountId, categoryId;
    private boolean externalTransfer; // 转账给其他人（外部）
    private String tagIds = "";
    private String date, time;
    private String attachment = "";
    private final List<String> tagNames = new ArrayList<>();

    private final EditText amountEt = U.et("0.00");
    private final EditText noteEt = U.et("备注（可选）");
    private final EditText toNoteEt = U.et("转入备注（可选）");
    private TextView accTv, toAccTv, catTv, tagTv, dateTv, timeTv, attachTv;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Models.Book book = DB.defaultBook();
        bookId = book.id;
        long txId = getIntent().getLongExtra("tx_id", 0);
        kind = getIntent().getIntExtra("kind", 0);
        if (txId > 0) {
            editTx = DB.tx(txId);
            kind = editTx.kind;
            accountId = editTx.accountId;
            toAccountId = editTx.toAccountId;
            externalTransfer = kind == 2 && toAccountId <= 0;
            categoryId = editTx.categoryId;
            tagIds = editTx.tagIds;
            date = editTx.date;
            time = editTx.time;
            attachment = editTx.attachment;
        } else {
            accountId = getIntent().getLongExtra("account_id", 0);
            if (accountId == 0) {
                List<Models.Account> accs = DB.accounts(bookId, false);
                if (!accs.isEmpty()) accountId = accs.get(0).id;
            }
            long catId = getIntent().getLongExtra("category_id", 0);
            if (catId > 0) categoryId = catId;
            date = U.today();
            time = U.nowTime();
        }
        build();
    }

    private void build() {
        setup(editTx == null ? "记一笔" : "编辑账单", null);
        if (kind < 0 || kind > 4) kind = 0;

        // 类型选择（选中态实时切换）
        LinearLayout kindRowL = U.row(this);
        String[] kinds = {"收入", "支出", "转账"};
        final int[] kindVals = {1, 0, 2};
        final List<TextView> kindChips = new ArrayList<>();
        for (int i = 0; i < kinds.length; i++) {
            final int k = kindVals[i];
            TextView chip = U.chip(kinds[i], k == kind);
            chip.setOnClickListener(v -> { kind = k; refreshKindChips(kindChips, kindVals); refreshFields(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            lp.rightMargin = U.dp(6);
            if (i == kinds.length - 1) lp.rightMargin = 0;
            kindRowL.addView(chip, lp);
            kindChips.add(chip);
        }
        container.addView(kindRowL);

        // 金额（标准输入框，数字+小数键盘）
        amountEt.setText(editTx == null ? "" : String.valueOf(editTx.amount));
        amountEt.setHint("0.00");
        amountEt.setTextSize(30);
        amountEt.setTextColor(Palette.text);
        amountEt.setGravity(android.view.Gravity.END);
        amountEt.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        amountEt.setSingleLine(true);
        amountEt.setPadding(U.dp(12), U.dp(16), U.dp(12), U.dp(16));
        amountEt.setBackgroundColor(Palette.card);
        LinearLayout.LayoutParams amountLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        amountLp.bottomMargin = U.dp(8);
        amountEt.setLayoutParams(amountLp);
        container.addView(amountEt);

        // 分类
        catTv = fieldRow("分类", "选择分类");
        catTv.setOnClickListener(v -> pickCategory());
        // 账户（记账自动扣款/入账）
        accTv = fieldRow("账户", "选择账户");
        accTv.setOnClickListener(v -> pickAccount());
        // 转入账户（转账）
        toAccTv = fieldRow("转入账户", "选择转入账户");
        toAccTv.setOnClickListener(v -> pickToAccount());
        // 日期时间
        dateTv = fieldRow("日期", date);
        dateTv.setOnClickListener(v -> U.pickDate(this, date, d -> { date = d; dateTv.setText(d); }));
        timeTv = fieldRow("时间", time);
        timeTv.setOnClickListener(v -> U.pickTime(this, time, t -> { time = t; timeTv.setText(t); }));

        // 标签
        tagTv = fieldRow("标签", "选择标签（可多选）");
        tagTv.setOnClickListener(v -> pickTags());

        // 备注
        noteEt.setPadding(U.dp(12), U.dp(10), U.dp(12), U.dp(10));
        noteEt.setBackgroundColor(Palette.card);
        noteEt.setSingleLine(false);
        noteEt.setMinLines(2);
        LinearLayout.LayoutParams noteLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        noteLp.bottomMargin = U.dp(8);
        noteEt.setLayoutParams(noteLp);
        if (editTx != null && editTx.note != null) noteEt.setText(editTx.note);
        container.addView(noteEt);

        // 转入备注（仅转账显示；转给其他人时填写对方名称/用途）
        toNoteEt.setHint("转入备注（对方名称/用途，可选）");
        toNoteEt.setPadding(U.dp(12), U.dp(10), U.dp(12), U.dp(10));
        toNoteEt.setBackgroundColor(Palette.card);
        toNoteEt.setSingleLine(false);
        toNoteEt.setMinLines(2);
        LinearLayout.LayoutParams toNoteLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        toNoteLp.bottomMargin = U.dp(8);
        toNoteEt.setLayoutParams(toNoteLp);
        if (editTx != null && editTx.toNote != null) toNoteEt.setText(editTx.toNote);
        container.addView(toNoteEt);

        // 附件
        attachTv = fieldRow("附件", "添加图片/附件");
        attachTv.setOnClickListener(v -> pickAttachment());

        // 保存
        TextView save = U.tv(editTx == null ? "保 存" : "保存修改", 16, 0xFFFFFFFF, true);
        save.setGravity(android.view.Gravity.CENTER);
        save.setBackgroundColor(Palette.primary);
        save.setPadding(0, U.dp(14), 0, U.dp(14));
        save.setClickable(true);
        LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        saveLp.topMargin = U.dp(12);
        save.setLayoutParams(saveLp);
        save.setOnClickListener(v -> save());
        container.addView(save);

        if (editTx != null) {
            TextView del = U.tv("删除（移入回收站）", 14, Palette.expense, true);
            del.setGravity(android.view.Gravity.CENTER);
            del.setPadding(0, U.dp(12), 0, U.dp(12));
            del.setClickable(true);
            del.setOnClickListener(v -> U.confirm(this, "删除", "移入回收站后可恢复", () -> {
                DB.deleteTx(editTx.id);
                U.toast("已移入回收站");
                finish();
            }));
            container.addView(del);
        }

        refreshFields();
        if (editTx != null) refreshNames();
    }

    private TextView fieldRow(String title, String value) {
        LinearLayout row = U.row(this);
        row.setPadding(U.dp(12), U.dp(12), U.dp(12), U.dp(12));
        row.setBackgroundColor(Palette.card);
        row.addView(U.tv(title, 14, Palette.sub, false));
        TextView val = U.tv(value, 14, Palette.text, false);
        val.setGravity(android.view.Gravity.END);
        row.addView(val, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        row.addView(U.tv("›", 16, Palette.sub, false));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = U.dp(8);
        row.setLayoutParams(lp);
        container.addView(row);
        return val;
    }

    private void refreshKindChips(List<TextView> chips, int[] vals) {
        for (int i = 0; i < chips.size(); i++) {
            boolean sel = vals[i] == kind;
            chips.get(i).setTextColor(sel ? 0xFFFFFFFF : Palette.sub);
            chips.get(i).setTypeface(sel ? android.graphics.Typeface.DEFAULT_BOLD : android.graphics.Typeface.DEFAULT);
            chips.get(i).setBackgroundColor(sel ? Palette.primary : Palette.chipBg);
        }
    }

    private void refreshFields() {
        boolean transfer = kind == 2;
        toAccTv.setVisibility(transfer ? View.VISIBLE : View.GONE);
        toNoteEt.setVisibility(transfer ? View.VISIBLE : View.GONE);
        if (!transfer) { toAccountId = 0; externalTransfer = false; }
        if (kind == 2) categoryId = 0;
        amountEt.setTextColor(kind == 0 ? Palette.expense : kind == 1 ? Palette.income : Palette.text);
        refreshNames();
    }

    private void refreshNames() {
        Models.Account acc = DB.account(accountId);
        accTv.setText(acc == null ? "选择账户" : acc.name + "（" + U.amount(acc.balance, acc.currency) + "）");
        Models.Account toAcc = DB.account(toAccountId);
        toAccTv.setText(externalTransfer ? "👤 转给其他人" : (toAcc == null ? "选择转入账户" : toAcc.name));
        Models.Category cat = DB.category(categoryId);
        catTv.setText(cat == null ? "选择分类" : cat.icon + " " + cat.name);
        tagTv.setText(tagIds.isEmpty() ? "选择标签（可多选）" : String.join("、", tagNames));
        dateTv.setText(date);
        timeTv.setText(time);
        attachTv.setText(attachment.isEmpty() ? "添加图片/附件" : "📎 已添加附件");
    }

    // ---- 选择器 ----
    private void pickCategory() {
        if (kind == 2) { U.toast("转账无需分类"); return; }
        List<Models.Category> cats = DB.categories(bookId, kind == 1 ? 1 : 0);
        List<String> items = new ArrayList<>();
        items.add("（无分类）");
        final List<Long> ids = new ArrayList<>();
        ids.add(0L);
        for (Models.Category c : cats) {
            items.add(c.icon + " " + c.name);
            ids.add(c.id);
        }
        items.add("＋ 新增分类");
        U.listDialog(this, "选择分类", items.toArray(new String[0]), w -> {
            if (w == items.size() - 1) {
                U.prompt(this, "新增分类名称", "", name -> {
                    if (!name.isEmpty()) {
                        Models.Category c = new Models.Category();
                        c.bookId = bookId; c.kind = kind == 1 ? 1 : 0;
                        c.name = name; c.icon = "🏷️";
                        c.color = Palette.catColor(System.currentTimeMillis());
                        categoryId = DB.addCategory(c);
                        refreshNames();
                    }
                });
            } else {
                categoryId = ids.get(w);
                refreshNames();
            }
        });
    }

    private void pickAccount() {
        List<Models.Account> accs = DB.accounts(bookId, false);
        if (accs.isEmpty()) { U.toast("暂无账户，请先到「账户」页创建账户"); return; }
        String[] names = new String[accs.size()];
        for (int i = 0; i < accs.size(); i++) names[i] = accs.get(i).name + "（" + U.amount(accs.get(i).balance, accs.get(i).currency) + "）";
        U.listDialog(this, "选择账户", names, w -> {
            accountId = accs.get(w).id;
            refreshNames();
        });
    }

    private void pickToAccount() {
        List<Models.Account> accs = DB.accounts(bookId, false);
        List<String> names = new ArrayList<>();
        final List<Long> ids = new ArrayList<>();
        names.add("👤 转给其他人（外部）");
        ids.add(0L);
        for (Models.Account a : accs) {
            if (a.id == accountId) continue;
            names.add(a.name);
            ids.add(a.id);
        }
        U.listDialog(this, "选择转入账户", names.toArray(new String[0]), w -> {
            externalTransfer = ids.get(w) == 0;
            toAccountId = externalTransfer ? 0 : ids.get(w);
            refreshNames();
        });
    }

    private void pickTags() {
        List<Models.Tag> tags = DB.tags(bookId);
        if (tags.isEmpty()) { U.toast("请先到「我的-分类与标签」添加标签"); return; }
        final boolean[] checked = new boolean[tags.size()];
        for (int i = 0; i < tags.size(); i++) {
            for (String s : tagIds.split(",")) {
                try {
                    if (Long.parseLong(s.trim()) == tags.get(i).id) { checked[i] = true; break; }
                } catch (Exception ignored) {}
            }
        }
        String[] names = new String[tags.size()];
        for (int i = 0; i < tags.size(); i++) names[i] = tags.get(i).name;
        new android.app.AlertDialog.Builder(this)
                .setTitle("选择标签（可多选）")
                .setMultiChoiceItems(names, checked, (d, w, isC) -> checked[w] = isC)
                .setPositiveButton("确定", (d, w) -> {
                    tagIds = "";
                    tagNames.clear();
                    for (int i = 0; i < checked.length; i++) {
                        if (checked[i]) {
                            if (!tagIds.isEmpty()) tagIds += ",";
                            tagIds += tags.get(i).id;
                            tagNames.add(tags.get(i).name);
                        }
                    }
                    refreshNames();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void pickAttachment() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        startActivityForResult(i, 100);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 100 && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try {
                File dir = new File(getFilesDir(), "attachments");
                dir.mkdirs();
                File f = new File(dir, U.nowStamp() + ".jpg");
                InputStream in = getContentResolver().openInputStream(uri);
                FileOutputStream out = new FileOutputStream(f);
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                out.close(); in.close();
                attachment = f.getAbsolutePath();
                attachTv.setText("📎 已添加附件");
                U.toast("附件已添加");
            } catch (Exception e) {
                U.toast("附件保存失败");
            }
        }
    }

    private double getAmount() {
        try { return Double.parseDouble(amountEt.getText().toString().trim()); }
        catch (Exception e) { return 0; }
    }

    private void save() {
        double amount = getAmount();
        if (amount <= 0) { U.toast("请输入有效金额"); return; }
        if (accountId <= 0) { U.toast("请选择账户"); return; }
        if (kind == 2 && !externalTransfer && toAccountId <= 0) { U.toast("请选择转入账户"); return; }
        Models.Account acc = DB.account(accountId);
        if (acc == null) { U.toast("账户不存在"); return; }

        Models.Tx t = new Models.Tx();
        t.id = editTx == null ? 0 : editTx.id;
        t.bookId = bookId;
        t.accountId = accountId;
        t.toAccountId = toAccountId;
        t.kind = kind;
        t.categoryId = kind == 2 ? 0 : categoryId;
        t.tagIds = tagIds;
        t.amount = amount;
        t.currency = acc.currency;
        t.date = date;
        t.time = time;
        t.note = noteEt.getText().toString().trim();
        t.toNote = kind == 2 ? toNoteEt.getText().toString().trim() : "";
        t.attachment = attachment;
        t.source = editTx == null ? "manual" : editTx.source;
        t.createdAt = editTx == null ? System.currentTimeMillis() : editTx.createdAt;
        t.rate = 1;
        t.local = DB.toBook(amount, acc.currency);
        if (kind == 2) {
            Models.Account toAcc = DB.account(toAccountId);
            if (toAcc != null) {
                if (acc.currency.equals(toAcc.currency)) t.rate = 1;
                else t.rate = DB.toBook(1, acc.currency) / DB.toBook(1, toAcc.currency);
            }
        }
        t.status = 0;

        if (editTx == null) {
            DB.addTx(t);
            U.toast("已记账");
        } else {
            DB.updateTx(editTx, t);
            U.toast("已保存");
        }
        setResult(RESULT_OK);
        finish();
    }
}
