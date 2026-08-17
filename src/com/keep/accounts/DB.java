package com.keep.accounts;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 数据层：SQLite 全部表结构与业务方法 */
public final class DB {

    private static DBHelper helper;

    public static synchronized void init(Context c) {
        if (helper == null) {
            try {
                helper = new DBHelper(c.getApplicationContext());
                helper.getWritableDatabase();
            } catch (Exception e) {
                // 数据库损坏自愈：删除损坏文件后重建
                try {
                    c.getApplicationContext().deleteDatabase("keep.db");
                } catch (Exception ignored) {}
                helper = new DBHelper(c.getApplicationContext());
                helper.getWritableDatabase();
            }
        }
    }

    public static synchronized SQLiteDatabase db() {
        return helper.getWritableDatabase();
    }

    // ================= 账本 =================
    public static List<Models.Book> books() {
        List<Models.Book> list = new ArrayList<>();
        Cursor c = db().rawQuery("SELECT * FROM books ORDER BY is_default DESC, id", null);
        while (c.moveToNext()) list.add(readBook(c));
        c.close();
        return list;
    }

    private static Models.Book readBook(Cursor c) {
        Models.Book b = new Models.Book();
        b.id = c.getLong(0); b.name = c.getString(1); b.note = c.getString(2);
        b.currency = c.getString(3); b.isDefault = c.getInt(4) == 1;
        return b;
    }

    public static Models.Book defaultBook() {
        Cursor c = db().rawQuery("SELECT * FROM books WHERE is_default=1 LIMIT 1", null);
        Models.Book b = null;
        if (c.moveToFirst()) b = readBook(c);
        c.close();
        if (b == null) {
            List<Models.Book> all = books();
            if (!all.isEmpty()) b = all.get(0);
        }
        return b;
    }

    public static Models.Book book(long id) {
        Cursor c = db().rawQuery("SELECT * FROM books WHERE id=?", new String[]{String.valueOf(id)});
        Models.Book b = null;
        if (c.moveToFirst()) b = readBook(c);
        c.close();
        return b;
    }

    public static long addBook(String name, String note, String currency) {
        ContentValues v = new ContentValues();
        v.put("name", name); v.put("note", note); v.put("currency", currency);
        v.put("is_default", books().isEmpty() ? 1 : 0);
        return db().insert("books", null, v);
    }

    public static void updateBook(long id, String name, String note, String currency) {
        ContentValues v = new ContentValues();
        v.put("name", name); v.put("note", note); v.put("currency", currency);
        db().update("books", v, "id=?", new String[]{String.valueOf(id)});
    }

    public static void setDefaultBook(long id) {
        db().execSQL("UPDATE books SET is_default=0");
        db().execSQL("UPDATE books SET is_default=1 WHERE id=" + id);
    }

    public static void deleteBook(long id) {
        db().delete("transactions", "book_id=?", new String[]{String.valueOf(id)});
        db().delete("accounts", "book_id=?", new String[]{String.valueOf(id)});
        db().delete("categories", "book_id=?", new String[]{String.valueOf(id)});
        db().delete("tags", "book_id=?", new String[]{String.valueOf(id)});
        db().delete("budgets", "book_id=?", new String[]{String.valueOf(id)});
        db().delete("goals", "book_id=?", new String[]{String.valueOf(id)});
        db().delete("books", "id=?", new String[]{String.valueOf(id)});
    }

    // ================= 账户 =================
    public static List<Models.Account> accounts(long bookId, boolean includeArchived) {
        List<Models.Account> list = new ArrayList<>();
        String sql = "SELECT * FROM accounts WHERE book_id=?";
        if (!includeArchived) sql += " AND archived=0";
        sql += " ORDER BY sort, id";
        Cursor c = db().rawQuery(sql, new String[]{String.valueOf(bookId)});
        while (c.moveToNext()) list.add(readAccount(c));
        c.close();
        return list;
    }

    private static Models.Account readAccount(Cursor c) {
        Models.Account a = new Models.Account();
        a.id = c.getLong(0); a.bookId = c.getLong(1); a.name = c.getString(2);
        a.type = c.getInt(3); a.currency = c.getString(4); a.balance = c.getDouble(5);
        a.initial = c.getDouble(6); a.creditLimit = c.getDouble(7); a.minPayRate = c.getDouble(8);
        a.billDay = c.getInt(9); a.repayDay = c.getInt(10); a.icon = c.getString(11);
        a.color = c.getInt(12); a.archived = c.getInt(13) == 1; a.hidden = c.getInt(14) == 1;
        a.sort = c.getInt(15); a.note = c.getString(16);
        return a;
    }

    public static Models.Account account(long id) {
        Cursor c = db().rawQuery("SELECT * FROM accounts WHERE id=?", new String[]{String.valueOf(id)});
        Models.Account a = null;
        if (c.moveToFirst()) a = readAccount(c);
        c.close();
        return a;
    }

    public static long addAccount(Models.Account a) {
        ContentValues v = new ContentValues();
        v.put("book_id", a.bookId); v.put("name", a.name); v.put("type", a.type);
        v.put("currency", a.currency); v.put("balance", a.balance); v.put("initial", a.initial);
        v.put("credit_limit", a.creditLimit); v.put("min_pay_rate", a.minPayRate);
        v.put("bill_day", a.billDay); v.put("repay_day", a.repayDay); v.put("icon", a.icon);
        v.put("color", a.color); v.put("archived", a.archived ? 1 : 0); v.put("hidden", a.hidden ? 1 : 0);
        v.put("sort", a.sort); v.put("note", a.note);
        return db().insert("accounts", null, v);
    }

    public static void updateAccount(Models.Account a) {
        ContentValues v = new ContentValues();
        v.put("name", a.name); v.put("type", a.type); v.put("currency", a.currency);
        v.put("balance", a.balance); v.put("initial", a.initial); v.put("credit_limit", a.creditLimit);
        v.put("min_pay_rate", a.minPayRate); v.put("bill_day", a.billDay); v.put("repay_day", a.repayDay);
        v.put("icon", a.icon); v.put("color", a.color); v.put("archived", a.archived ? 1 : 0);
        v.put("hidden", a.hidden ? 1 : 0); v.put("sort", a.sort); v.put("note", a.note);
        db().update("accounts", v, "id=?", new String[]{String.valueOf(a.id)});
    }

    public static void updateBalance(long id, double newBalance) {
        db().execSQL("UPDATE accounts SET balance=? WHERE id=?", new Object[]{newBalance, id});
    }

    /** 归档（软删除） */
    public static void archiveAccount(long id) {
        db().execSQL("UPDATE accounts SET archived=1 WHERE id=?", new Object[]{id});
    }

    public static void restoreAccount(long id) {
        db().execSQL("UPDATE accounts SET archived=0 WHERE id=?", new Object[]{id});
    }

    public static void purgeAccount(long id) {
        db().delete("transactions", "account_id=? OR to_account_id=?", new String[]{String.valueOf(id), String.valueOf(id)});
        db().delete("accounts", "id=?", new String[]{String.valueOf(id)});
    }

    public static String typeName(int type) {
        switch (type) {
            case 0: return "现金";
            case 1: return "储蓄卡";
            case 2: return "信用卡";
            case 3: return "电子钱包";
            default: return "账户";
        }
    }

    // ================= 分类 =================
    public static List<Models.Category> categories(long bookId, int kind) {
        List<Models.Category> list = new ArrayList<>();
        Cursor c = db().rawQuery("SELECT * FROM categories WHERE book_id=? AND kind=? ORDER BY sort, id",
                new String[]{String.valueOf(bookId), String.valueOf(kind)});
        while (c.moveToNext()) {
            Models.Category cat = new Models.Category();
            cat.id = c.getLong(0); cat.bookId = c.getLong(1); cat.kind = c.getInt(2);
            cat.parentId = c.getLong(3); cat.name = c.getString(4); cat.icon = c.getString(5);
            cat.color = c.getInt(6); cat.sort = c.getInt(7); cat.system = c.getInt(8) == 1;
            list.add(cat);
        }
        c.close();
        return list;
    }

    public static Models.Category category(long id) {
        Cursor c = db().rawQuery("SELECT * FROM categories WHERE id=?", new String[]{String.valueOf(id)});
        Models.Category cat = null;
        if (c.moveToFirst()) {
            cat = new Models.Category();
            cat.id = c.getLong(0); cat.bookId = c.getLong(1); cat.kind = c.getInt(2);
            cat.parentId = c.getLong(3); cat.name = c.getString(4); cat.icon = c.getString(5);
            cat.color = c.getInt(6); cat.sort = c.getInt(7); cat.system = c.getInt(8) == 1;
        }
        c.close();
        return cat;
    }

    public static long addCategory(Models.Category cat) {
        ContentValues v = new ContentValues();
        v.put("book_id", cat.bookId); v.put("kind", cat.kind); v.put("parent_id", cat.parentId);
        v.put("name", cat.name); v.put("icon", cat.icon); v.put("color", cat.color);
        v.put("sort", cat.sort); v.put("is_system", cat.system ? 1 : 0);
        return db().insert("categories", null, v);
    }

    public static void updateCategory(Models.Category cat) {
        ContentValues v = new ContentValues();
        v.put("name", cat.name); v.put("icon", cat.icon); v.put("color", cat.color);
        v.put("sort", cat.sort); v.put("parent_id", cat.parentId);
        db().update("categories", v, "id=?", new String[]{String.valueOf(cat.id)});
    }

    public static void deleteCategory(long id) {
        db().delete("transactions", "category_id=?", new String[]{String.valueOf(id)});
        db().delete("rules", "category_id=?", new String[]{String.valueOf(id)});
        db().delete("budgets", "scope_id=?", new String[]{String.valueOf(id)});
        db().delete("categories", "id=?", new String[]{String.valueOf(id)});
    }

    // ================= 标签/商家/成员/项目 =================
    public static List<Models.Tag> tags(long bookId) {
        List<Models.Tag> list = new ArrayList<>();
        Cursor c = db().rawQuery("SELECT * FROM tags WHERE book_id=? ORDER BY id", new String[]{String.valueOf(bookId)});
        while (c.moveToNext()) {
            Models.Tag t = new Models.Tag();
            t.id = c.getLong(0); t.bookId = c.getLong(1); t.name = c.getString(2); t.color = c.getInt(3);
            list.add(t);
        }
        c.close();
        return list;
    }

    public static long addTag(long bookId, String name, int color) {
        ContentValues v = new ContentValues();
        v.put("book_id", bookId); v.put("name", name); v.put("color", color);
        return db().insert("tags", null, v);
    }

    public static void updateTag(long id, String name, int color) {
        ContentValues v = new ContentValues();
        v.put("name", name); v.put("color", color);
        db().update("tags", v, "id=?", new String[]{String.valueOf(id)});
    }

    public static void deleteTag(long id) {
        db().delete("tags", "id=?", new String[]{String.valueOf(id)});
    }

    public static List<Models.Merchant> merchants(long bookId) {
        List<Models.Merchant> list = new ArrayList<>();
        Cursor c = db().rawQuery("SELECT * FROM merchants WHERE book_id=? ORDER BY id", new String[]{String.valueOf(bookId)});
        while (c.moveToNext()) {
            Models.Merchant m = new Models.Merchant();
            m.id = c.getLong(0); m.bookId = c.getLong(1); m.name = c.getString(2);
            list.add(m);
        }
        c.close();
        return list;
    }

    public static long addMerchant(long bookId, String name) {
        ContentValues v = new ContentValues();
        v.put("book_id", bookId); v.put("name", name);
        return db().insert("merchants", null, v);
    }

    public static void deleteMerchant(long id) { db().delete("merchants", "id=?", new String[]{String.valueOf(id)}); }

    public static List<Models.Member> members(long bookId) {
        List<Models.Member> list = new ArrayList<>();
        Cursor c = db().rawQuery("SELECT * FROM members WHERE book_id=? ORDER BY id", new String[]{String.valueOf(bookId)});
        while (c.moveToNext()) {
            Models.Member m = new Models.Member();
            m.id = c.getLong(0); m.bookId = c.getLong(1); m.name = c.getString(2);
            m.role = c.getInt(3); m.color = c.getInt(4);
            list.add(m);
        }
        c.close();
        return list;
    }

    public static long addMember(long bookId, String name, int role, int color) {
        ContentValues v = new ContentValues();
        v.put("book_id", bookId); v.put("name", name); v.put("role", role); v.put("color", color);
        return db().insert("members", null, v);
    }

    public static void deleteMember(long id) { db().delete("members", "id=?", new String[]{String.valueOf(id)}); }

    public static List<Models.Project> projects(long bookId) {
        List<Models.Project> list = new ArrayList<>();
        Cursor c = db().rawQuery("SELECT * FROM projects WHERE book_id=? ORDER BY id", new String[]{String.valueOf(bookId)});
        while (c.moveToNext()) {
            Models.Project p = new Models.Project();
            p.id = c.getLong(0); p.bookId = c.getLong(1); p.name = c.getString(2);
            list.add(p);
        }
        c.close();
        return list;
    }

    public static long addProject(long bookId, String name) {
        ContentValues v = new ContentValues();
        v.put("book_id", bookId); v.put("name", name);
        return db().insert("projects", null, v);
    }

    public static void deleteProject(long id) { db().delete("projects", "id=?", new String[]{String.valueOf(id)}); }

    // ================= 交易 =================
    public static long addTx(Models.Tx t) {
        if (t.local == 0 && t.amount != 0) t.local = toBook(t.amount, t.currency);
        if (t.currency == null || t.currency.isEmpty()) t.currency = "CNY";
        ContentValues v = txValues(t);
        long id = db().insert("transactions", null, v);
        t.id = id;
        if (t.status == 0) applyBalance(t, 1);
        if (t.kind == 0) {
            checkBudgets(t);
        }
        return id;
    }

    public static void updateTx(Models.Tx oldT, Models.Tx t) {
        if (oldT.status == 0) applyBalance(oldT, -1);
        if (t.local == 0 && t.amount != 0) t.local = toBook(t.amount, t.currency);
        db().update("transactions", txValues(t), "id=?", new String[]{String.valueOf(t.id)});
        if (t.status == 0) applyBalance(t, 1);
    }

    private static ContentValues txValues(Models.Tx t) {
        ContentValues v = new ContentValues();
        v.put("book_id", t.bookId); v.put("account_id", t.accountId);
        v.put("to_account_id", t.toAccountId); v.put("kind", t.kind);
        v.put("category_id", t.categoryId); v.put("tag_ids", t.tagIds);
        v.put("project_id", t.projectId); v.put("amount", t.amount);
        v.put("currency", t.currency); v.put("rate", t.rate); v.put("local", t.local);
        v.put("date", t.date); v.put("time", t.time); v.put("note", t.note);
        v.put("to_note", t.toNote);
        v.put("status", t.status); v.put("source", t.source);
        v.put("attachment", t.attachment); v.put("invoice_no", t.invoiceNo);
        v.put("reimbursable", t.reimbursable ? 1 : 0); v.put("reimbursed", t.reimbursed ? 1 : 0);
        v.put("created_at", t.createdAt == 0 ? System.currentTimeMillis() : t.createdAt);
        return v;
    }

    /** 应用/回退余额；sign=1 应用，sign=-1 回退 */
    private static void applyBalance(Models.Tx t, int sign) {
        try {
            switch (t.kind) {
                case 0: // 支出
                    changeBalance(t.accountId, -t.amount * sign);
                    break;
                case 1: // 收入
                    changeBalance(t.accountId, t.amount * sign);
                    break;
                case 2: { // 转账
                    changeBalance(t.accountId, -t.amount * sign);
                    if (t.toAccountId > 0) changeBalance(t.toAccountId, t.amount * t.rate * sign);
                    break;
                }
                case 3: // 退款/冲销
                    changeBalance(t.accountId, t.amount * sign);
                    break;
                case 4: // 余额调整
                    changeBalance(t.accountId, t.amount * sign);
                    break;
            }
        } catch (Exception ignored) {}
    }

    private static void changeBalance(long accountId, double delta) {
        db().execSQL("UPDATE accounts SET balance = balance + ? WHERE id=?",
                new Object[]{delta, accountId});
    }

    /** 回收站：软删除并回退余额 */
    public static void deleteTx(long id) {
        Models.Tx t = tx(id);
        if (t == null) return;
        if (t.status == 0) applyBalance(t, -1);
        db().execSQL("UPDATE transactions SET status=2 WHERE id=?", new Object[]{id});
    }

    public static void restoreTx(long id) {
        Models.Tx t = tx(id);
        if (t == null) return;
        db().execSQL("UPDATE transactions SET status=0 WHERE id=?", new Object[]{id});
        if (t.status == 2) applyBalance(t, 1);
    }

    /** 审批通过：状态置正常并应用余额 */
    public static void approveTx(long id) {
        Models.Tx t = tx(id);
        if (t == null || t.status != 1) return;
        db().execSQL("UPDATE transactions SET status=0 WHERE id=?", new Object[]{id});
        applyBalance(t, 1);
    }

    public static void purgeTx(long id) { db().delete("transactions", "id=?", new String[]{String.valueOf(id)}); }

    public static void setTxStatus(long id, int status) {
        db().execSQL("UPDATE transactions SET status=? WHERE id=?", new Object[]{status, id});
    }

    public static Models.Tx tx(long id) {
        Cursor c = db().rawQuery("SELECT * FROM transactions WHERE id=?", new String[]{String.valueOf(id)});
        Models.Tx t = null;
        if (c.moveToFirst()) t = readTx(c);
        c.close();
        return t;
    }

    private static Models.Tx readTx(Cursor c) {
        Models.Tx t = new Models.Tx();
        t.id = c.getLong(0); t.bookId = c.getLong(1); t.accountId = c.getLong(2);
        t.toAccountId = c.getLong(3); t.kind = c.getInt(4); t.categoryId = c.getLong(5);
        t.tagIds = c.getString(6); t.projectId = c.getLong(9);
        t.amount = c.getDouble(10); t.currency = c.getString(11);
        t.rate = c.getDouble(12); t.local = c.getDouble(13); t.date = c.getString(14);
        t.time = c.getString(15); t.note = c.getString(16); t.status = c.getInt(17);
        t.source = c.getString(18); t.attachment = c.getString(19); t.invoiceNo = c.getString(20);
        t.reimbursable = c.getInt(21) == 1; t.reimbursed = c.getInt(22) == 1;
        t.createdAt = c.getLong(23);
        try { t.toNote = c.getString(24); } catch (Exception ignored) {}
        return t;
    }

    /** 流水列表：where 为可选的额外 SQL（不含 WHERE 关键字），order 可选 */
    public static List<Models.Tx> txs(long bookId, String where, String order) {
        List<Models.Tx> list = new ArrayList<>();
        String sql = "SELECT * FROM transactions WHERE book_id=? AND status!=2";
        List<String> args = new ArrayList<>();
        args.add(String.valueOf(bookId));
        if (where != null && !where.isEmpty()) {
            sql += " AND " + where;
        }
        sql += " ORDER BY " + (order == null ? "date DESC, time DESC, id DESC" : order);
        Cursor c = db().rawQuery(sql, args.toArray(new String[0]));
        while (c.moveToNext()) list.add(readTx(c));
        c.close();
        return list;
    }

    /** 回收站列表 */
    public static List<Models.Tx> recycleTxs(long bookId) {
        List<Models.Tx> list = new ArrayList<>();
        Cursor c = db().rawQuery("SELECT * FROM transactions WHERE book_id=? AND status=2 ORDER BY id DESC",
                new String[]{String.valueOf(bookId)});
        while (c.moveToNext()) list.add(readTx(c));
        c.close();
        return list;
    }

    public static List<Models.Tx> pendingTxs(long bookId) {
        List<Models.Tx> list = new ArrayList<>();
        Cursor c = db().rawQuery("SELECT * FROM transactions WHERE book_id=? AND status=1 ORDER BY date DESC, id DESC",
                new String[]{String.valueOf(bookId)});
        while (c.moveToNext()) list.add(readTx(c));
        c.close();
        return list;
    }

    public static double sumExpense(long bookId, String from, String to) {
        return sumKind(bookId, 0, from, to) - sumKind(bookId, 3, from, to);
    }

    public static double sumIncome(long bookId, String from, String to) {
        return sumKind(bookId, 1, from, to);
    }

    public static double sumKind(long bookId, int kind, String from, String to) {
        String sql = "SELECT COALESCE(SUM(local),0) FROM transactions WHERE book_id=? AND kind=? AND status IN (0,3)";
        List<String> args = new ArrayList<>();
        args.add(String.valueOf(bookId)); args.add(String.valueOf(kind));
        if (from != null && to != null) { sql += " AND date>=? AND date<=?"; args.add(from); args.add(to); }
        Cursor c = db().rawQuery(sql, args.toArray(new String[0]));
        double v = 0;
        if (c.moveToFirst()) v = c.getDouble(0);
        c.close();
        return v;
    }

    /** 分类汇总（用于报表） */
    public static double[][] categorySums(long bookId, int kind, String from, String to) {
        String sql = "SELECT category_id, COALESCE(SUM(local),0) FROM transactions WHERE book_id=? AND kind=? AND status IN (0,3)";
        List<String> args = new ArrayList<>();
        args.add(String.valueOf(bookId)); args.add(String.valueOf(kind));
        if (from != null && to != null) { sql += " AND date>=? AND date<=?"; args.add(from); args.add(to); }
        sql += " GROUP BY category_id";
        Cursor c = db().rawQuery(sql, args.toArray(new String[0]));
        double[][] r = new double[c.getCount()][2];
        int i = 0;
        while (c.moveToNext()) { r[i][0] = c.getLong(0); r[i][1] = c.getDouble(1); i++; }
        c.close();
        return r;
    }

    /** 每日收支序列（热力图/趋势） */
    public static double[] dailySums(long bookId, String from, String to, boolean expense) {
        String sql = "SELECT date, COALESCE(SUM(local),0) FROM transactions WHERE book_id=? AND kind=? AND status IN (0,3) AND date>=? AND date<=? GROUP BY date";
        Cursor c = db().rawQuery(sql, new String[]{String.valueOf(bookId), String.valueOf(expense ? 0 : 1), from, to});
        java.util.Map<String, Double> map = new java.util.HashMap<>();
        while (c.moveToNext()) map.put(c.getString(0), c.getDouble(1));
        c.close();
        java.util.List<String> days = new ArrayList<>();
        String d = from;
        while (d.compareTo(to) <= 0) { days.add(d); d = U.addDays(d, 1); }
        double[] out = new double[days.size()];
        for (int i = 0; i < days.size(); i++) {
            Double v = map.get(days.get(i));
            out[i] = v == null ? 0 : v;
        }
        return out;
    }

    /** 月序列（近 n 个月收支） */
    public static double[] monthlySums(long bookId, int months, boolean expense) {
        double[] out = new double[months];
        String ym = U.currentMonth();
        for (int i = months - 1; i >= 0; i--) {
            out[i] = sumKind(bookId, expense ? 0 : 1, U.monthStart(ym), U.monthEnd(ym)) - (expense ? sumKind(bookId, 3, U.monthStart(ym), U.monthEnd(ym)) : 0);
            ym = U.addMonths(ym + "-01", -1).substring(0, 7);
        }
        return out;
    }

    /** 净资产：资产类账户(现金/储蓄卡/电子钱包) - 负债类账户(信用卡) */
    public static double netAssets(long bookId) {
        String sql = "SELECT COALESCE(SUM(CASE WHEN type IN (0,1,3) THEN balance ELSE 0 END),0) - " +
                "COALESCE(SUM(CASE WHEN type = 2 THEN balance ELSE 0 END),0) FROM accounts WHERE book_id=? AND archived=0";
        Cursor c = db().rawQuery(sql, new String[]{String.valueOf(bookId)});
        double v = 0;
        if (c.moveToFirst()) v = c.getDouble(0);
        c.close();
        return v;
    }

    /** 总余额：全部未归档账户余额按汇率折算为本币之和（含信用卡欠款为负、应收应付等） */
    public static double totalBalance(long bookId) {
        double total = 0;
        for (Models.Account a : accounts(bookId, false)) {
            if (a.hidden) continue;
            total += toBook(a.balance, a.currency);
        }
        return total;
    }

    // ================= 汇率 =================
    public static double getRate(String code) {
        if (code == null || code.isEmpty()) return 1;
        Cursor c = db().rawQuery("SELECT rate FROM currencies WHERE code=?", new String[]{code});
        double r = 1;
        if (c.moveToFirst()) r = c.getDouble(0);
        c.close();
        return r;
    }

    public static void setRate(String code, String name, double rate) {
        db().execSQL("INSERT OR REPLACE INTO currencies(code,name,rate) VALUES(?,?,?)", new Object[]{code, name, rate});
    }

    public static List<Models.Rate> rates() {
        List<Models.Rate> list = new ArrayList<>();
        Cursor c = db().rawQuery("SELECT * FROM currencies ORDER BY code", null);
        while (c.moveToNext()) {
            Models.Rate r = new Models.Rate();
            r.code = c.getString(0); r.name = c.getString(1); r.rate = c.getDouble(2);
            list.add(r);
        }
        c.close();
        return list;
    }

    /** 外币金额折合本币 */
    public static double toBook(double amount, String currency) {
        Models.Book b = defaultBook();
        String base = b == null ? "CNY" : b.currency;
        double baseRate = getRate(base);
        double curRate = getRate(currency);
        return amount * curRate / baseRate;
    }

    // ================= 关键词规则 =================
    public static List<Models.Rule> rules(long bookId) {
        List<Models.Rule> list = new ArrayList<>();
        Cursor c = db().rawQuery("SELECT * FROM rules WHERE book_id=? ORDER BY id", new String[]{String.valueOf(bookId)});
        while (c.moveToNext()) {
            Models.Rule r = new Models.Rule();
            r.id = c.getLong(0); r.bookId = c.getLong(1); r.keyword = c.getString(2);
            r.categoryId = c.getLong(3); r.tagId = c.getLong(4);
            list.add(r);
        }
        c.close();
        return list;
    }

    public static long addRule(long bookId, String keyword, long categoryId, long tagId) {
        ContentValues v = new ContentValues();
        v.put("book_id", bookId); v.put("keyword", keyword);
        v.put("category_id", categoryId); v.put("tag_id", tagId);
        return db().insert("rules", null, v);
    }

    public static void deleteRule(long id) { db().delete("rules", "id=?", new String[]{String.valueOf(id)}); }

    /** 依据规则自动归类（关键词命中备注） */
    public static void applyRules(Models.Tx t) {
        if (t.note == null || t.note.isEmpty()) return;
        List<Models.Rule> rs = rules(t.bookId);
        for (Models.Rule r : rs) {
            if (r.keyword.isEmpty()) continue;
            if (t.note.contains(r.keyword)) {
                ContentValues v = new ContentValues();
                if (r.categoryId > 0 && t.categoryId == 0) v.put("category_id", r.categoryId);
                if (r.tagId > 0 && !hasTag(t.tagIds, r.tagId)) {
                    String ids = t.tagIds == null ? "" : t.tagIds;
                    v.put("tag_ids", ids.isEmpty() ? String.valueOf(r.tagId) : ids + "," + r.tagId);
                }
                if (v.size() > 0) db().update("transactions", v, "id=?", new String[]{String.valueOf(t.id)});
                break;
            }
        }
    }

    private static boolean hasTag(String tagIds, long tagId) {
        if (tagIds == null || tagIds.isEmpty()) return false;
        for (String s : tagIds.split(",")) {
            try { if (Long.parseLong(s.trim()) == tagId) return true; } catch (Exception ignored) {}
        }
        return false;
    }

    // ================= 预算 =================
    public static List<Models.Budget> budgets(long bookId) {
        List<Models.Budget> list = new ArrayList<>();
        Cursor c = db().rawQuery("SELECT * FROM budgets WHERE book_id=? ORDER BY id", new String[]{String.valueOf(bookId)});
        while (c.moveToNext()) {
            Models.Budget b = new Models.Budget();
            b.id = c.getLong(0); b.bookId = c.getLong(1); b.name = c.getString(2);
            b.scopeType = c.getString(3); b.scopeId = c.getLong(4); b.amount = c.getDouble(5);
            b.period = c.getString(6); b.startDate = c.getString(7); b.endDate = c.getString(8);
            b.rollover = c.getInt(9) == 1; b.templateId = c.getLong(10);
            list.add(b);
        }
        c.close();
        return list;
    }

    public static long addBudget(Models.Budget b) {
        ContentValues v = new ContentValues();
        v.put("book_id", b.bookId); v.put("name", b.name); v.put("scope_type", b.scopeType);
        v.put("scope_id", b.scopeId); v.put("amount", b.amount); v.put("period", b.period);
        v.put("start_date", b.startDate); v.put("end_date", b.endDate);
        v.put("rollover", b.rollover ? 1 : 0); v.put("template_id", b.templateId);
        return db().insert("budgets", null, v);
    }

    public static void updateBudget(Models.Budget b) {
        ContentValues v = new ContentValues();
        v.put("name", b.name); v.put("scope_type", b.scopeType); v.put("scope_id", b.scopeId);
        v.put("amount", b.amount); v.put("period", b.period);
        v.put("start_date", b.startDate); v.put("end_date", b.endDate);
        v.put("rollover", b.rollover ? 1 : 0); v.put("template_id", b.templateId);
        db().update("budgets", v, "id=?", new String[]{String.valueOf(b.id)});
    }

    public static void deleteBudget(long id) { db().delete("budgets", "id=?", new String[]{String.valueOf(id)}); }

    public static String[] budgetRange(Models.Budget b) {
        switch (b.period) {
            case "monthly": return new String[]{U.monthStart(U.currentMonth()), U.monthEnd(U.currentMonth())};
            case "weekly": return U.weekRange();
            case "yearly": return new String[]{U.currentYear() + "-01-01", U.currentYear() + "-12-31"};
            default: return new String[]{b.startDate, b.endDate};
        }
    }

    public static double budgetSpent(Models.Budget b) {
        String[] rng = budgetRange(b);
        String from = rng[0], to = rng[1];
        String sql;
        if ("all".equals(b.scopeType)) {
            return sumExpense(b.bookId, from, to);
        } else if ("category".equals(b.scopeType)) {
            sql = "SELECT COALESCE(SUM(local),0) FROM transactions WHERE book_id=? AND kind=0 AND status IN (0,3) AND category_id=? AND date>=? AND date<=?";
        } else if ("tag".equals(b.scopeType)) {
            sql = "SELECT COALESCE(SUM(local),0) FROM transactions WHERE book_id=? AND kind=0 AND status IN (0,3) AND (','||tag_ids||',') LIKE '%,'||?||',%' AND date>=? AND date<=?";
        } else {
            sql = "SELECT COALESCE(SUM(local),0) FROM transactions WHERE book_id=? AND kind=0 AND status IN (0,3) AND member_id=? AND date>=? AND date<=?";
        }
        Cursor c = db().rawQuery(sql, new String[]{String.valueOf(b.bookId), String.valueOf(b.scopeId), from, to});
        double v = 0;
        if (c.moveToFirst()) v = c.getDouble(0);
        c.close();
        return v;
    }

    /** 预算超支提醒 */
    public static void checkBudgets(Models.Tx t) {
        try {
            List<Models.Budget> bs = budgets(t.bookId);
            StringBuilder msg = new StringBuilder();
            for (Models.Budget b : bs) {
                if (b.amount <= 0) continue;
                double spent = budgetSpent(b);
                if (spent > b.amount) msg.append(b.name).append(" 已超支 ").append(U.money(spent - b.amount)).append("\n");
            }
            if (msg.length() > 0) {
                NotificationService.notify(U.ctx, App.CH_BUDGET, "预算超支提醒", msg.toString().trim());
            }
        } catch (Exception ignored) {}
    }

    // ================= 模板 =================
    public static List<Models.Template> templates(long bookId) {
        List<Models.Template> list = new ArrayList<>();
        Cursor c = db().rawQuery("SELECT * FROM templates WHERE book_id=? ORDER BY id", new String[]{String.valueOf(bookId)});
        while (c.moveToNext()) {
            Models.Template t = new Models.Template();
            t.id = c.getLong(0); t.bookId = c.getLong(1); t.name = c.getString(2);
            t.kind = c.getInt(3); t.categoryId = c.getLong(4); t.accountId = c.getLong(5);
            t.amount = c.getDouble(6); t.note = c.getString(7); t.icon = c.getString(8);
            list.add(t);
        }
        c.close();
        return list;
    }

    public static long addTemplate(Models.Template t) {
        ContentValues v = new ContentValues();
        v.put("book_id", t.bookId); v.put("name", t.name); v.put("kind", t.kind);
        v.put("category_id", t.categoryId); v.put("account_id", t.accountId);
        v.put("amount", t.amount); v.put("note", t.note); v.put("icon", t.icon);
        return db().insert("templates", null, v);
    }

    public static void deleteTemplate(long id) { db().delete("templates", "id=?", new String[]{String.valueOf(id)}); }

    // ================= 周期账 =================
    public static List<Models.Recurring> recurrings(long bookId) {
        List<Models.Recurring> list = new ArrayList<>();
        Cursor c = db().rawQuery("SELECT * FROM recurring WHERE book_id=? ORDER BY id", new String[]{String.valueOf(bookId)});
        while (c.moveToNext()) {
            Models.Recurring r = new Models.Recurring();
            r.id = c.getLong(0); r.bookId = c.getLong(1); r.name = c.getString(2);
            r.kind = c.getInt(3); r.categoryId = c.getLong(4); r.accountId = c.getLong(5);
            r.amount = c.getDouble(6); r.note = c.getString(7); r.freq = c.getString(8);
            r.dayOfMonth = c.getInt(9); r.weekday = c.getInt(10);
            r.nextDate = c.getString(11); r.lastGen = c.getString(12);
            r.enabled = c.getInt(13) == 1;
            list.add(r);
        }
        c.close();
        return list;
    }

    public static long addRecurring(Models.Recurring r) {
        ContentValues v = new ContentValues();
        v.put("book_id", r.bookId); v.put("name", r.name); v.put("kind", r.kind);
        v.put("category_id", r.categoryId); v.put("account_id", r.accountId);
        v.put("amount", r.amount); v.put("note", r.note); v.put("freq", r.freq);
        v.put("day_of_month", r.dayOfMonth); v.put("weekday", r.weekday);
        v.put("next_date", r.nextDate); v.put("last_gen", r.lastGen);
        v.put("enabled", r.enabled ? 1 : 0);
        return db().insert("recurring", null, v);
    }

    public static void updateRecurring(Models.Recurring r) {
        ContentValues v = new ContentValues();
        v.put("name", r.name); v.put("kind", r.kind); v.put("category_id", r.categoryId);
        v.put("account_id", r.accountId); v.put("amount", r.amount); v.put("note", r.note);
        v.put("freq", r.freq); v.put("day_of_month", r.dayOfMonth); v.put("weekday", r.weekday);
        v.put("next_date", r.nextDate); v.put("last_gen", r.lastGen);
        v.put("enabled", r.enabled ? 1 : 0);
        db().update("recurring", v, "id=?", new String[]{String.valueOf(r.id)});
    }

    public static void deleteRecurring(long id) { db().delete("recurring", "id=?", new String[]{String.valueOf(id)}); }

    /** 生成到期周期账 */
    public static int runRecurring() {
        int generated = 0;
        String today = U.today();
        List<Models.Book> bs = books();
        for (Models.Book b : bs) {
            for (Models.Recurring r : recurrings(b.id)) {
                if (!r.enabled || r.nextDate == null || r.nextDate.isEmpty()) continue;
                if (r.nextDate.compareTo(today) > 0) continue;
                Models.Account acc = account(r.accountId);
                if (acc == null || acc.archived) continue;
                Models.Tx t = new Models.Tx();
                t.bookId = b.id; t.accountId = r.accountId; t.kind = r.kind;
                t.categoryId = r.categoryId; t.amount = r.amount;
                t.currency = acc.currency; t.rate = 1; t.local = toBook(r.amount, acc.currency);
                t.date = today; t.time = U.nowTime();
                t.note = (r.note == null || r.note.isEmpty()) ? r.name : r.note;
                t.status = 0; t.source = "recurring";
                addTx(t);
                r.lastGen = today;
                r.nextDate = nextRecurringDate(r);
                updateRecurring(r);
                generated++;
            }
        }
        return generated;
    }

    public static String nextRecurringDate(Models.Recurring r) {
        String base = (r.lastGen != null && !r.lastGen.isEmpty()) ? r.lastGen : U.today();
        switch (r.freq) {
            case "daily": return U.addDays(base, 1);
            case "weekly": return U.addDays(base, 7);
            case "monthly": return U.addMonths(base, 1);
            case "yearly": return U.addMonths(base, 12);
            default: return U.addDays(base, 1);
        }
    }

    // ================= 提醒 =================
    public static List<Models.Reminder> reminders() {
        List<Models.Reminder> list = new ArrayList<>();
        Cursor c = db().rawQuery("SELECT * FROM reminders ORDER BY at_millis", null);
        while (c.moveToNext()) {
            Models.Reminder r = new Models.Reminder();
            r.id = c.getLong(0); r.type = c.getString(1); r.refId = c.getLong(2);
            r.title = c.getString(3); r.message = c.getString(4); r.atMillis = c.getLong(5);
            r.repeatDay = c.getInt(6); r.done = c.getInt(7) == 1;
            list.add(r);
        }
        c.close();
        return list;
    }

    public static long addReminder(Models.Reminder r) {
        ContentValues v = new ContentValues();
        v.put("type", r.type); v.put("ref_id", r.refId); v.put("title", r.title);
        v.put("message", r.message); v.put("at_millis", r.atMillis);
        v.put("repeat_day", r.repeatDay); v.put("done", r.done ? 1 : 0);
        return db().insert("reminders", null, v);
    }

    public static void updateReminder(Models.Reminder r) {
        ContentValues v = new ContentValues();
        v.put("title", r.title); v.put("message", r.message); v.put("at_millis", r.atMillis);
        v.put("repeat_day", r.repeatDay); v.put("done", r.done ? 1 : 0);
        db().update("reminders", v, "id=?", new String[]{String.valueOf(r.id)});
    }

    public static void deleteReminder(long id) { db().delete("reminders", "id=?", new String[]{String.valueOf(id)}); }

    // ================= 储蓄目标 =================
    public static List<Models.Goal> goals(long bookId) {
        List<Models.Goal> list = new ArrayList<>();
        Cursor c = db().rawQuery("SELECT * FROM goals WHERE book_id=? ORDER BY id", new String[]{String.valueOf(bookId)});
        while (c.moveToNext()) {
            Models.Goal g = new Models.Goal();
            g.id = c.getLong(0); g.bookId = c.getLong(1); g.name = c.getString(2);
            g.target = c.getDouble(3); g.saved = c.getDouble(4);
            g.color = c.getInt(6); g.note = c.getString(7); g.done = c.getInt(8) == 1;
            list.add(g);
        }
        c.close();
        return list;
    }

    public static long addGoal(Models.Goal g) {
        ContentValues v = new ContentValues();
        v.put("book_id", g.bookId); v.put("name", g.name); v.put("target", g.target);
        v.put("saved", g.saved); v.put("color", g.color);
        v.put("note", g.note); v.put("done", g.done ? 1 : 0);
        return db().insert("goals", null, v);
    }

    public static void updateGoal(Models.Goal g) {
        ContentValues v = new ContentValues();
        v.put("name", g.name); v.put("target", g.target); v.put("saved", g.saved);
        v.put("color", g.color); v.put("note", g.note);
        v.put("done", g.done ? 1 : 0);
        db().update("goals", v, "id=?", new String[]{String.valueOf(g.id)});
    }

    public static void deleteGoal(long id) { db().delete("goals", "id=?", new String[]{String.valueOf(id)}); }

    // ================= 备份/导出 =================
    public static String exportJSON(long bookId) {
        try {
            JSONObject root = new JSONObject();
            Models.Book b = book(bookId);
            if (b == null) return null;
            root.put("app", "记账Keep Accounts");
            root.put("version", 1);
            root.put("book", bookJSON(b));
            JSONArray arr;
            arr = new JSONArray();
            for (Models.Account a : accounts(bookId, true)) arr.put(accountJSON(a));
            root.put("accounts", arr);
            for (int kind = 0; kind <= 1; kind++) {
                arr = new JSONArray();
                for (Models.Category cat : categories(bookId, kind)) arr.put(categoryJSON(cat));
                root.put(kind == 0 ? "categories_expense" : "categories_income", arr);
            }
            arr = new JSONArray();
            for (Models.Tag t : tags(bookId)) { JSONObject o = new JSONObject(); o.put("name", t.name); o.put("color", t.color); arr.put(o); }
            root.put("tags", arr);
            arr = new JSONArray();
            for (Models.Project p : projects(bookId)) { JSONObject o = new JSONObject(); o.put("name", p.name); arr.put(o); }
            root.put("projects", arr);
            arr = new JSONArray();
            for (Models.Tx t : txs(bookId, null, "id")) arr.put(txJSON(t));
            root.put("transactions", arr);
            arr = new JSONArray();
            for (Models.Rule r : rules(bookId)) { JSONObject o = new JSONObject(); o.put("keyword", r.keyword); o.put("category_id", r.categoryId); o.put("tag_id", r.tagId); arr.put(o); }
            root.put("rules", arr);
            arr = new JSONArray();
            for (Models.Budget bd : budgets(bookId)) arr.put(budgetJSON(bd));
            root.put("budgets", arr);
            arr = new JSONArray();
            for (Models.Template t : templates(bookId)) { JSONObject o = new JSONObject(); o.put("name", t.name); o.put("kind", t.kind); o.put("category_id", t.categoryId); o.put("account_id", t.accountId); o.put("amount", t.amount); o.put("note", t.note); o.put("icon", t.icon); arr.put(o); }
            root.put("templates", arr);
            arr = new JSONArray();
            for (Models.Recurring r : recurrings(bookId)) { JSONObject o = new JSONObject(); o.put("name", r.name); o.put("kind", r.kind); o.put("category_id", r.categoryId); o.put("account_id", r.accountId); o.put("amount", r.amount); o.put("note", r.note); o.put("freq", r.freq); o.put("day_of_month", r.dayOfMonth); o.put("weekday", r.weekday); o.put("next_date", r.nextDate); o.put("enabled", r.enabled); arr.put(o); }
            root.put("recurring", arr);
            arr = new JSONArray();
            for (Models.Goal g : goals(bookId)) { JSONObject o = new JSONObject(); o.put("name", g.name); o.put("target", g.target); o.put("saved", g.saved); o.put("color", g.color); o.put("note", g.note); o.put("done", g.done); arr.put(o); }
            root.put("goals", arr);
            return root.toString(1);
        } catch (Exception e) { return null; }
    }

    public static String importJSON(String json, long bookId) {
        try {
            JSONObject root = new JSONObject(json);
            JSONArray arr;
            arr = root.optJSONArray("accounts");
            if (arr != null) for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Models.Account a = new Models.Account();
                a.bookId = bookId; a.name = o.optString("name", "账户");
                a.type = o.optInt("type", 0); a.currency = o.optString("currency", "CNY");
                a.balance = o.optDouble("balance", 0); a.initial = o.optDouble("balance", 0);
                a.creditLimit = o.optDouble("credit_limit", 0); a.minPayRate = o.optDouble("min_pay_rate", 0.1);
                a.billDay = o.optInt("bill_day", 1); a.repayDay = o.optInt("repay_day", 10);
                a.color = o.optInt("color", Palette.catColor(i + 1)); a.sort = i;
                a.note = o.optString("note", "");
                addAccount(a);
            }
            java.util.Map<String, Long> catMap = new java.util.HashMap<>();
            for (int kind = 0; kind <= 1; kind++) {
                arr = root.optJSONArray(kind == 0 ? "categories_expense" : "categories_income");
                if (arr == null) continue;
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    Models.Category cat = new Models.Category();
                    cat.bookId = bookId; cat.kind = kind;
                    cat.name = o.optString("name", "分类"); cat.icon = o.optString("icon", "📦");
                    cat.color = o.optInt("color", Palette.catColor(i + 1)); cat.sort = i;
                    long id = addCategory(cat);
                    catMap.put(kind + ":" + o.optString("name"), id);
                }
            }
            java.util.Map<String, Long> tagMap = new java.util.HashMap<>();
            arr = root.optJSONArray("tags");
            if (arr != null) for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                long id = addTag(bookId, o.optString("name", "标签"), o.optInt("color", Palette.catColor(i + 1)));
                tagMap.put(o.optString("name"), id);
            }
            java.util.Map<String, Long> projectMap = new java.util.HashMap<>();
            arr = root.optJSONArray("projects");
            if (arr != null) for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                long id = addProject(bookId, o.optString("name", "项目"));
                projectMap.put(o.optString("name"), id);
            }
            List<Models.Account> accs = accounts(bookId, true);
            arr = root.optJSONArray("transactions");
            int count = 0;
            if (arr != null) for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Models.Tx t = new Models.Tx();
                t.bookId = bookId;
                long aid = o.optLong("account_id", 0);
                t.accountId = aid > 0 && aid <= accs.size() ? accs.get((int) (aid - 1)).id : 0;
                long taid = o.optLong("to_account_id", 0);
                t.toAccountId = taid > 0 && taid <= accs.size() ? accs.get((int) (taid - 1)).id : 0;
                t.kind = o.optInt("kind", 0);
                Long cid = catMap.get(t.kind + ":" + o.optString("category_name"));
                t.categoryId = cid == null ? 0 : cid;
                StringBuilder tags = new StringBuilder();
                JSONArray tg = o.optJSONArray("tags");
                if (tg != null) for (int j = 0; j < tg.length(); j++) {
                    Long tid = tagMap.get(tg.getString(j));
                    if (tid != null) { if (tags.length() > 0) tags.append(","); tags.append(tid); }
                }
                t.tagIds = tags.toString();
                Long pid = projectMap.get(o.optString("project_name"));
                t.projectId = pid == null ? 0 : pid;
                t.amount = o.optDouble("amount", 0);
                t.currency = o.optString("currency", "CNY");
                t.rate = o.optDouble("rate", 1);
                t.local = o.optDouble("local", t.amount);
                t.date = o.optString("date", U.today());
                t.time = o.optString("time", "00:00");
                t.note = o.optString("note", "");
                t.toNote = o.optString("to_note", "");
                t.status = 0; t.source = "import";
                rawInsertTx(t);
                count++;
            }
            return "导入完成：" + count + " 笔交易";
        } catch (Exception e) {
            return "导入失败：" + e.getMessage();
        }
    }

    /** 原样插入交易（不应用余额、不触发规则/提醒），用于导入 */
    private static void rawInsertTx(Models.Tx t) {
        if (t.currency == null || t.currency.isEmpty()) t.currency = "CNY";
        ContentValues v = txValues(t);
        v.put("created_at", System.currentTimeMillis());
        db().insert("transactions", null, v);
    }

    private static JSONObject bookJSON(Models.Book b) throws Exception {
        JSONObject o = new JSONObject();
        o.put("name", b.name); o.put("note", b.note); o.put("currency", b.currency);
        return o;
    }

    private static JSONObject accountJSON(Models.Account a) throws Exception {
        JSONObject o = new JSONObject();
        o.put("name", a.name); o.put("type", a.type); o.put("currency", a.currency);
        o.put("balance", a.balance); o.put("credit_limit", a.creditLimit);
        o.put("min_pay_rate", a.minPayRate); o.put("bill_day", a.billDay);
        o.put("repay_day", a.repayDay); o.put("color", a.color); o.put("note", a.note);
        return o;
    }

    private static JSONObject categoryJSON(Models.Category cat) throws Exception {
        JSONObject o = new JSONObject();
        o.put("name", cat.name); o.put("icon", cat.icon); o.put("color", cat.color);
        return o;
    }

    private static JSONObject txJSON(Models.Tx t) throws Exception {
        JSONObject o = new JSONObject();
        o.put("account_id", t.accountId); o.put("to_account_id", t.toAccountId);
        o.put("kind", t.kind); o.put("category_name", categoryName(t.categoryId));
        JSONArray tags = new JSONArray();
        for (String s : t.tagIds.split(",")) {
            if (s.trim().isEmpty()) continue;
            try {
                Models.Tag tg = tag(Long.parseLong(s.trim()));
                if (tg != null) tags.put(tg.name);
            } catch (Exception ignored) {}
        }
        o.put("tags", tags);
        o.put("project_name", nameOf("projects", t.projectId));
        o.put("amount", t.amount); o.put("currency", t.currency); o.put("rate", t.rate);
        o.put("local", t.local); o.put("date", t.date); o.put("time", t.time);
        o.put("note", t.note); o.put("to_note", t.toNote);
        o.put("status", t.status); o.put("source", t.source);
        return o;
    }

    private static JSONObject budgetJSON(Models.Budget b) throws Exception {
        JSONObject o = new JSONObject();
        o.put("name", b.name); o.put("scope_type", b.scopeType); o.put("scope_id", b.scopeId);
        o.put("amount", b.amount); o.put("period", b.period);
        o.put("start_date", b.startDate); o.put("end_date", b.endDate);
        o.put("rollover", b.rollover);
        return o;
    }

    public static String categoryName(long id) {
        Models.Category cat = category(id);
        return cat == null ? "" : cat.name;
    }

    public static Models.Tag tag(long id) {
        Cursor c = db().rawQuery("SELECT * FROM tags WHERE id=?", new String[]{String.valueOf(id)});
        Models.Tag t = null;
        if (c.moveToFirst()) { t = new Models.Tag(); t.id = c.getLong(0); t.bookId = c.getLong(1); t.name = c.getString(2); t.color = c.getInt(3); }
        c.close();
        return t;
    }

    private static String nameOf(String table, long id) {
        if (id <= 0) return "";
        Cursor c = db().rawQuery("SELECT name FROM " + table + " WHERE id=?", new String[]{String.valueOf(id)});
        String s = "";
        if (c.moveToFirst()) s = c.getString(0);
        c.close();
        return s;
    }

    public static String nameOfPublic(String table, long id) { return nameOf(table, id); }

    // ================= CSV =================
    public static String exportCSV(long bookId) {
        StringBuilder sb = new StringBuilder();
        sb.append("日期,时间,类型,金额,币种,分类,账户,转入账户,标签,备注,转入备注,状态\n");
        for (Models.Tx t : txs(bookId, null, "date, time")) {
            sb.append(t.date).append(',');
            sb.append(t.time).append(',');
            sb.append(kindName(t.kind)).append(',');
            sb.append(t.amount).append(',');
            sb.append(t.currency).append(',');
            sb.append(U.csvEscape(categoryName(t.categoryId))).append(',');
            Models.Account a = account(t.accountId);
            sb.append(U.csvEscape(a == null ? "" : a.name)).append(',');
            Models.Account ta = account(t.toAccountId);
            sb.append(U.csvEscape(ta == null ? "" : ta.name)).append(',');
            StringBuilder tags = new StringBuilder();
            for (String s : t.tagIds.split(",")) {
                if (s.trim().isEmpty()) continue;
                try {
                    Models.Tag tg = tag(Long.parseLong(s.trim()));
                    if (tg != null) { if (tags.length() > 0) tags.append("|"); tags.append(tg.name); }
                } catch (Exception ignored) {}
            }
            sb.append(U.csvEscape(tags.toString())).append(',');
            sb.append(U.csvEscape(t.note)).append(',');
            sb.append(U.csvEscape(t.toNote)).append(',');
            sb.append(statusName(t.status)).append('\n');
        }
        return sb.toString();
    }

    public static String importCSV(String csv, long bookId) {
        String[] lines = csv.split("\n");
        java.util.Map<String, Long> accountMap = new java.util.HashMap<>();
        for (Models.Account a : accounts(bookId, true)) accountMap.put(a.name, a.id);
        java.util.Map<String, Long> catMap = new java.util.HashMap<>();
        for (int k = 0; k <= 1; k++) for (Models.Category cat : categories(bookId, k)) catMap.put(cat.name, cat.id);
        java.util.Map<String, Long> tagMap = new java.util.HashMap<>();
        for (Models.Tag t : tags(bookId)) tagMap.put(t.name, t.id);
        int ok = 0, skip = 0;
        for (int i = 1; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;
            String[] f = U.csvSplit(line);
            if (f.length < 5) { skip++; continue; }
            try {
                Models.Tx t = new Models.Tx();
                t.bookId = bookId;
                t.date = f[0].trim();
                t.time = f.length > 1 ? f[1].trim() : "00:00";
                t.kind = kindCode(f.length > 2 ? f[2].trim() : "支出");
                t.amount = Double.parseDouble(f[3].trim());
                t.currency = f.length > 4 ? f[4].trim() : "CNY";
                if (t.currency.isEmpty()) t.currency = "CNY";
                String catName = f.length > 5 ? f[5].trim() : "";
                Long cid = catMap.get(catName);
                if (cid == null && !catName.isEmpty()) {
                    Models.Category cat = new Models.Category();
                    cat.bookId = bookId; cat.kind = t.kind == 1 ? 1 : 0; cat.name = catName;
                    cat.icon = "📦"; cat.color = Palette.catColor(catMap.size() + 1);
                    cid = addCategory(cat);
                    catMap.put(catName, cid);
                }
                t.categoryId = cid == null ? 0 : cid;
                String accName = f.length > 6 ? f[6].trim() : "";
                Long aid = accountMap.get(accName);
                if (aid == null && !accName.isEmpty()) {
                    Models.Account a = new Models.Account();
                    a.bookId = bookId; a.name = accName; a.type = 0; a.currency = t.currency;
                    a.color = Palette.catColor(accountMap.size() + 1);
                    aid = addAccount(a);
                    accountMap.put(accName, aid);
                }
                t.accountId = aid == null ? 0 : aid;
                String toName = f.length > 7 ? f[7].trim() : "";
                Long toId = accountMap.get(toName);
                if (toId == null && !toName.isEmpty()) {
                    Models.Account a = new Models.Account();
                    a.bookId = bookId; a.name = toName; a.type = 0; a.currency = t.currency;
                    a.color = Palette.catColor(accountMap.size() + 1);
                    toId = addAccount(a);
                    accountMap.put(toName, toId);
                }
                t.toAccountId = toId == null ? 0 : toId;
                StringBuilder tags = new StringBuilder();
                if (f.length > 8) for (String s : f[8].split("\\|")) {
                    s = s.trim();
                    if (s.isEmpty()) continue;
                    Long tid = tagMap.get(s);
                    if (tid == null) { tid = addTag(bookId, s, Palette.catColor(tagMap.size() + 1)); tagMap.put(s, tid); }
                    if (tags.length() > 0) tags.append(",");
                    tags.append(tid);
                }
                t.tagIds = tags.toString();
                t.note = f.length > 9 ? f[9].trim() : "";
                t.toNote = f.length > 10 ? f[10].trim() : "";
                t.status = 0; t.source = "import";
                t.local = toBook(t.amount, t.currency);
                t.rate = 1;
                rawInsertTx(t);
                ok++;
            } catch (Exception e) { skip++; }
        }
        return "导入完成：" + ok + " 笔，跳过 " + skip + " 行";
    }

    public static String kindName(int kind) {
        switch (kind) {
            case 0: return "支出"; case 1: return "收入"; case 2: return "转账";
            case 3: return "退款"; case 4: return "调整"; default: return "支出";
        }
    }

    private static int kindCode(String name) {
        if ("收入".equals(name)) return 1;
        if ("转账".equals(name)) return 2;
        if ("退款".equals(name)) return 3;
        if ("调整".equals(name)) return 4;
        return 0;
    }

    public static String statusName(int status) {
        switch (status) {
            case 0: return "正常"; case 1: return "待审批"; case 2: return "回收站";
            case 3: return "已对账"; default: return "正常";
        }
    }

    // ================= 数据库 =================
    private static class DBHelper extends SQLiteOpenHelper {
        DBHelper(Context c) { super(c, "keep.db", null, 2); }

        @Override
        public void onCreate(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE books(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, note TEXT, currency TEXT, is_default INTEGER)");
            db.execSQL("CREATE TABLE accounts(id INTEGER PRIMARY KEY AUTOINCREMENT, book_id INTEGER, name TEXT, type INTEGER, currency TEXT, balance REAL, initial REAL, credit_limit REAL, min_pay_rate REAL, bill_day INTEGER, repay_day INTEGER, icon TEXT, color INTEGER, archived INTEGER, hidden INTEGER, sort INTEGER, note TEXT)");
            db.execSQL("CREATE TABLE categories(id INTEGER PRIMARY KEY AUTOINCREMENT, book_id INTEGER, kind INTEGER, parent_id INTEGER, name TEXT, icon TEXT, color INTEGER, sort INTEGER, is_system INTEGER)");
            db.execSQL("CREATE TABLE tags(id INTEGER PRIMARY KEY AUTOINCREMENT, book_id INTEGER, name TEXT, color INTEGER)");
            db.execSQL("CREATE TABLE merchants(id INTEGER PRIMARY KEY AUTOINCREMENT, book_id INTEGER, name TEXT)");
            db.execSQL("CREATE TABLE members(id INTEGER PRIMARY KEY AUTOINCREMENT, book_id INTEGER, name TEXT, role INTEGER, color INTEGER)");
            db.execSQL("CREATE TABLE projects(id INTEGER PRIMARY KEY AUTOINCREMENT, book_id INTEGER, name TEXT)");
            db.execSQL("CREATE TABLE transactions(id INTEGER PRIMARY KEY AUTOINCREMENT, book_id INTEGER, account_id INTEGER, to_account_id INTEGER, kind INTEGER, category_id INTEGER, tag_ids TEXT, merchant_id INTEGER, member_id INTEGER, project_id INTEGER, amount REAL, currency TEXT, rate REAL, local REAL, date TEXT, time TEXT, note TEXT, status INTEGER, source TEXT, attachment TEXT, invoice_no TEXT, reimbursable INTEGER, reimbursed INTEGER, created_at INTEGER, to_note TEXT)");
            db.execSQL("CREATE TABLE rules(id INTEGER PRIMARY KEY AUTOINCREMENT, book_id INTEGER, keyword TEXT, category_id INTEGER, tag_id INTEGER)");
            db.execSQL("CREATE TABLE budgets(id INTEGER PRIMARY KEY AUTOINCREMENT, book_id INTEGER, name TEXT, scope_type TEXT, scope_id INTEGER, amount REAL, period TEXT, start_date TEXT, end_date TEXT, rollover INTEGER, template_id INTEGER)");
            db.execSQL("CREATE TABLE templates(id INTEGER PRIMARY KEY AUTOINCREMENT, book_id INTEGER, name TEXT, kind INTEGER, category_id INTEGER, account_id INTEGER, amount REAL, note TEXT, icon TEXT)");
            db.execSQL("CREATE TABLE recurring(id INTEGER PRIMARY KEY AUTOINCREMENT, book_id INTEGER, name TEXT, kind INTEGER, category_id INTEGER, account_id INTEGER, amount REAL, note TEXT, freq TEXT, day_of_month INTEGER, weekday INTEGER, next_date TEXT, last_gen TEXT, enabled INTEGER)");
            db.execSQL("CREATE TABLE reminders(id INTEGER PRIMARY KEY AUTOINCREMENT, type TEXT, ref_id INTEGER, title TEXT, message TEXT, at_millis INTEGER, repeat_day INTEGER, done INTEGER)");
            db.execSQL("CREATE TABLE goals(id INTEGER PRIMARY KEY AUTOINCREMENT, book_id INTEGER, name TEXT, target REAL, saved REAL, deadline TEXT, color INTEGER, note TEXT, done INTEGER)");
            db.execSQL("CREATE TABLE currencies(code TEXT PRIMARY KEY, name TEXT, rate REAL)");
            seed(db);
        }

        @Override
        public void onUpgrade(SQLiteDatabase db, int oldV, int newV) {
            // 温和迁移：仅新增列，保留用户数据
            if (oldV < 2) {
                try { db.execSQL("ALTER TABLE transactions ADD COLUMN to_note TEXT"); } catch (Exception ignored) {}
            }
        }

        private void seed(SQLiteDatabase db) {
            long bookId = db.insert("books", null, cv("name", "我的账本", "note", "个人日常账本", "currency", "CNY", "is_default", 1));
            // 账户由用户手动创建，不预置空账户
            String[][] exp = {
                    {"餐饮", "🍜"}, {"交通", "🚌"}, {"购物", "🛒"}, {"居住", "🏠"}, {"娱乐", "🎮"},
                    {"医疗", "💊"}, {"教育", "📚"}, {"人情", "🎁"}, {"旅行", "✈️"}, {"通讯", "📱"}, {"其他", "📦"}
            };
            for (int i = 0; i < exp.length; i++) {
                db.insert("categories", null, cv("book_id", bookId, "kind", 0, "name", exp[i][0], "icon", exp[i][1],
                        "color", Palette.catColor(i + 1), "sort", i, "is_system", 1));
            }
            String[][] inc = {
                    {"工资", "💼"}, {"奖金", "🏆"}, {"理财", "📈"}, {"兼职", "💻"}, {"其他", "💰"}
            };
            for (int i = 0; i < inc.length; i++) {
                db.insert("categories", null, cv("book_id", bookId, "kind", 1, "name", inc[i][0], "icon", inc[i][1],
                        "color", Palette.catColor(i + 1), "sort", i, "is_system", 1));
            }
            String[][] tags = {{"必需", "0"}, {"可选", "1"}, {"奢侈", "2"}, {"家用", "3"}, {"工作", "4"}};
            for (String[] t : tags) {
                db.insert("tags", null, cv("book_id", bookId, "name", t[0], "color", Palette.catColor(Integer.parseInt(t[1]) + 3)));
            }
            db.insert("members", null, cv("book_id", bookId, "name", "我", "role", 1, "color", Palette.catColor(0)));
            String[][] rates = {
                    {"CNY", "人民币", "1"}, {"USD", "美元", "7.15"}, {"EUR", "欧元", "7.75"}, {"JPY", "日元", "0.048"},
                    {"HKD", "港币", "0.92"}, {"GBP", "英镑", "9.05"}, {"KRW", "韩元", "0.0053"}, {"TWD", "新台币", "0.22"},
                    {"AUD", "澳元", "4.72"}, {"CAD", "加元", "5.25"}, {"SGD", "新加坡元", "5.35"}, {"THB", "泰铢", "0.20"},
                    {"RUB", "卢布", "0.078"}, {"INR", "卢比", "0.086"}
            };
            for (String[] r : rates) {
                db.insert("currencies", null, cv("code", r[0], "name", r[1], "rate", Double.parseDouble(r[2])));
            }
        }

        private static ContentValues cv(Object... kv) {
            ContentValues v = new ContentValues();
            for (int i = 0; i < kv.length; i += 2) {
                Object k = kv[i], val = kv[i + 1];
                if (val instanceof Integer) v.put((String) k, (Integer) val);
                else if (val instanceof Long) v.put((String) k, (Long) val);
                else if (val instanceof Double) v.put((String) k, (Double) val);
                else v.put((String) k, String.valueOf(val));
            }
            return v;
        }
    }

    private DB() {}
}
