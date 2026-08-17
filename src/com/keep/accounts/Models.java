package com.keep.accounts;

/** 数据模型：全部为公有字段的轻量 POJO */
public final class Models {

    public static class Book {
        public long id;
        public String name = "";
        public String note = "";
        public String currency = "CNY";
        public boolean isDefault;
    }

    public static class Account {
        public long id;
        public long bookId;
        public String name = "";
        public int type = 0;          // 0现金 1储蓄卡 2信用卡 3电子钱包 4投资 5借出 6借入 7应收 8应付
        public String currency = "CNY";
        public double balance;
        public double initial;
        public double creditLimit;    // 信用卡额度
        public double minPayRate = 0.1; // 最低还款比例
        public int billDay = 1;       // 账单日
        public int repayDay = 10;     // 还款日
        public String icon = "";
        public int color;
        public boolean archived, hidden;
        public int sort;
        public String note = "";
    }

    public static class Category {
        public long id;
        public long bookId;
        public int kind;              // 0支出 1收入
        public long parentId;
        public String name = "";
        public String icon = "";
        public int color;
        public int sort;
        public boolean system;
    }

    public static class Tag { public long id; public long bookId; public String name = ""; public int color; }
    public static class Merchant { public long id; public long bookId; public String name = ""; }
    public static class Member { public long id; public long bookId; public String name = ""; public int role; public int color; }
    public static class Project { public long id; public long bookId; public String name = ""; }

    public static class Tx {
        public long id;
        public long bookId;
        public long accountId, toAccountId;
        public int kind;              // 0支出 1收入 2转账 3退款(兼容旧数据) 4余额调整
        public long categoryId;
        public String tagIds = "";
        public long projectId;
        public double amount;
        public String currency = "CNY";
        public double rate = 1;       // 折合本币汇率(amount * rate = local)
        public double local;          // 折合账本币值
        public String date = "", time = "", note = "", toNote = "";
        public int status;            // 0正常 2回收站 3已对账
        public String source = "manual";
        public String attachment = "";
        public String invoiceNo = "";
        public boolean reimbursable, reimbursed;
        public long createdAt;
    }

    public static class Rule { public long id; public long bookId; public String keyword = ""; public long categoryId; public long tagId; }

    public static class Budget {
        public long id;
        public long bookId;
        public String name = "";
        public String scopeType = "all"; // all/category/tag
        public long scopeId;
        public double amount;
        public String period = "monthly"; // monthly/weekly/yearly/custom
        public String startDate = "", endDate = "";
        public boolean rollover;
        public long templateId;
    }

    public static class Template {
        public long id; public long bookId;
        public String name = "";
        public int kind;
        public long categoryId, accountId;
        public double amount;
        public String note = "", icon = "";
    }

    public static class Recurring {
        public long id; public long bookId;
        public String name = "";
        public int kind;
        public long categoryId, accountId;
        public double amount;
        public String note = "";
        public String freq = "monthly"; // daily/weekly/monthly/yearly
        public int dayOfMonth = 1;
        public int weekday;            // 1-7 周一~周日
        public String nextDate = "", lastGen = "";
        public boolean enabled = true;
    }

    public static class Reminder {
        public long id;
        public String type = "custom"; // custom/repay/budget/recurring
        public long refId;
        public String title = "", message = "";
        public long atMillis;
        public int repeatDay;          // 每月重复日 0=不重复
        public boolean done;
    }

    public static class Goal {
        public long id; public long bookId;
        public String name = "";
        public double target, saved;
        public int color;
        public String note = "";
        public boolean done;
    }

    public static class Rate {
        public String code = "";
        public String name = "";
        public double rate = 1;        // 1 外币 = rate 本币
    }

    private Models() {}
}
