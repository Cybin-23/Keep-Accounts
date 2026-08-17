package com.keep.accounts;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 关于页：按实际功能介绍 */
public class About extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setup("关于", null);

        LinearLayout head = U.col(this);
        head.setGravity(android.view.Gravity.CENTER);
        head.setPadding(0, U.dp(16), 0, U.dp(8));
        TextView icon = U.tv("📒", 48, Palette.text, false);
        head.addView(icon);
        TextView name = U.tv("记账Keep Accounts", 20, Palette.text, true);
        head.addView(name);
        TextView ver = U.tv("版本 1.0.0", 13, Palette.sub, false);
        head.addView(ver);
        container.addView(head);

        TextView desc = U.tv("一款本地记账应用，数据全部保存在手机本机，不联网。功能如下：", 13, Palette.sub, false);
        desc.setPadding(U.dp(2), U.dp(12), 0, U.dp(6));
        container.addView(desc);

        String[] features = {
                "• 记账：收入、支出、转账（本账户互转或转给其他人，双备注），选择账户自动扣款/入账",
                "• 账户：现金 / 储蓄卡 / 信用卡 / 电子钱包，手动创建与管理，总余额汇总，账户余额可直接修改",
                "• 分类与标签：默认收支分类，可设置颜色与多级子分类，标签与分类同页管理",
                "• 预算：总/分类/标签预算，月/周/年/自定义周期，进度条与超支提醒，首页查看进度",
                "• 统计：本周/本月/上月/今年/自定义 时间段收支统计，饼图/柱状图/折线图，分类排行",
                "• 日历：自选日期，查看当天收支与账单明细",
                "• 储蓄目标：设定金额，首页进度条跟踪",
                "• 多账本：可创建多个账本并在「我的」顶部切换管理",
                "• 数据：CSV/JSON 导入导出、本地自动备份、PDF 报表、回收站",
                "• 外观：浅色/深色主题，可自定义 UI 主色（色板或输入 RGB/HTML 色号）"
        };
        for (String f : features) {
            TextView t = U.tv(f, 13, Palette.text, false);
            t.setPadding(U.dp(2), U.dp(4), 0, 0);
            container.addView(t);
        }

        TextView tip = U.tv("提示：所有数据保存在本机，请定期在「导入导出」中备份到其他位置。", 12, Palette.accent, false);
        tip.setPadding(U.dp(2), U.dp(14), 0, 0);
        container.addView(tip);
    }
}
