package com.keep.accounts;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import java.util.Calendar;

/** Canvas 自绘图表（饼图/柱状图/折线图/日历热力图），零第三方依赖 */
public final class ChartViews {

    /** 饼图 */
    public static class PieChartView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String[] labels;
        private final double[] values;
        private final int[] colors;

        public PieChartView(Context c, String[] labels, double[] values, int[] colors) {
            super(c);
            this.labels = labels;
            this.values = values;
            this.colors = colors;
        }

        @Override
        protected void onMeasure(int w, int h) {
            setMeasuredDimension(resolveSize(U.dp(260), w), resolveSize(U.dp(260), h));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth(), h = getHeight();
            double total = 0;
            for (double v : values) total += v;
            if (total <= 0) {
                paint.setColor(Palette.sub);
                paint.setTextSize(U.sp(13));
                paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText("暂无数据", w / 2f, h / 2f, paint);
                return;
            }
            int size = Math.min(w, h) - U.dp(40);
            float cx = U.dp(30) + size / 2f;
            float cy = h / 2f;
            RectF rect = new RectF(cx - size / 2f, cy - size / 2f, cx + size / 2f, cy + size / 2f);
            float start = -90f;
            for (int i = 0; i < values.length; i++) {
                if (values[i] <= 0) continue;
                float sweep = (float) (values[i] / total * 360f);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(colors[i]);
                canvas.drawArc(rect, start, sweep - 1f, true, paint);
                start += sweep;
            }
            // 图例
            paint.setTextSize(U.sp(12));
            paint.setTextAlign(Paint.Align.LEFT);
            float ly = U.dp(16);
            int lx = size + U.dp(50);
            for (int i = 0; i < labels.length; i++) {
                if (values[i] <= 0) continue;
                paint.setColor(colors[i]);
                canvas.drawRect(lx, ly - U.dp(8), lx + U.dp(10), ly + U.dp(2), paint);
                paint.setColor(Palette.text);
                canvas.drawText(labels[i] + " " + Math.round(values[i] / total * 100) + "%", lx + U.dp(14), ly, paint);
                ly += U.dp(18);
            }
        }
    }

    /** 分组柱状图（如 6 个月收支对比） */
    public static class GroupBarChartView extends View {
        private final String[] labels;
        private final double[] a, b;
        private final String nameA, nameB;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public GroupBarChartView(Context c, String[] labels, double[] a, double[] b, String nameA, String nameB) {
            super(c);
            this.labels = labels; this.a = a; this.b = b; this.nameA = nameA; this.nameB = nameB;
        }

        @Override
        protected void onMeasure(int w, int h) {
            setMeasuredDimension(resolveSize(U.dp(340), w), resolveSize(U.dp(200), h));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth(), h = getHeight();
            double max = 1;
            for (double v : a) max = Math.max(max, v);
            for (double v : b) max = Math.max(max, v);
            float left = U.dp(30), right = w - U.dp(6), top = U.dp(12), bottom = h - U.dp(24);
            float plotW = right - left, plotH = bottom - top;
            int n = labels.length;
            float slot = plotW / n;
            float barW = Math.min(U.dp(14), slot / 3f);
            for (int i = 0; i < n; i++) {
                float x = left + slot * i + slot / 2f;
                float ha = (float) (a[i] / max * plotH);
                float hb = (float) (b[i] / max * plotH);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Palette.income);
                canvas.drawRect(x - barW - U.dp(2), bottom - ha, x - U.dp(2), bottom, paint);
                paint.setColor(Palette.expense);
                canvas.drawRect(x + U.dp(2), bottom - hb, x + barW + U.dp(2), bottom, paint);
                paint.setColor(Palette.sub);
                paint.setTextSize(U.sp(10));
                paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText(labels[i], x, bottom + U.dp(14), paint);
            }
            paint.setColor(Palette.text);
            paint.setTextSize(U.sp(11));
            paint.setTextAlign(Paint.Align.LEFT);
            paint.setColor(Palette.income);
            canvas.drawRect(left, U.dp(0), left + U.dp(10), U.dp(8), paint);
            paint.setColor(Palette.text);
            canvas.drawText(nameA, left + U.dp(14), U.dp(8), paint);
            paint.setColor(Palette.expense);
            canvas.drawRect(left + U.dp(90), U.dp(0), left + U.dp(100), U.dp(8), paint);
            paint.setColor(Palette.text);
            canvas.drawText(nameB, left + U.dp(104), U.dp(8), paint);
        }
    }

    /** 折线趋势图 */
    public static class LineChartView extends View {
        private final String[] labels;
        private final double[] values;
        private final int color;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public LineChartView(Context c, String[] labels, double[] values, int color) {
            super(c);
            this.labels = labels;
            this.values = values;
            this.color = color;
        }

        @Override
        protected void onMeasure(int w, int h) {
            setMeasuredDimension(resolveSize(U.dp(340), w), resolveSize(U.dp(170), h));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth(), h = getHeight();
            double max = 1;
            for (double v : values) max = Math.max(max, v);
            float left = U.dp(8), right = w - U.dp(8), top = U.dp(10), bottom = h - U.dp(22);
            float plotW = right - left, plotH = bottom - top;
            int n = values.length;
            if (n < 2) return;
            float[] xs = new float[n], ys = new float[n];
            for (int i = 0; i < n; i++) {
                xs[i] = left + plotW * i / (n - 1);
                ys[i] = bottom - (float) (values[i] / max * plotH);
            }
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(U.dp(2));
            paint.setColor(color);
            for (int i = 0; i < n - 1; i++) {
                canvas.drawLine(xs[i], ys[i], xs[i + 1], ys[i + 1], paint);
            }
            paint.setStyle(Paint.Style.FILL);
            for (int i = 0; i < n; i++) {
                canvas.drawCircle(xs[i], ys[i], U.dp(3), paint);
            }
            paint.setColor(Palette.sub);
            paint.setTextSize(U.sp(10));
            paint.setTextAlign(Paint.Align.CENTER);
            for (int i = 0; i < n; i++) {
                canvas.drawText(labels[i], xs[i], bottom + U.dp(14), paint);
            }
        }
    }

    /** 日历热力图（一个月） */
    public static class HeatmapView extends View {
        private final double[] values; // 当月每天
        private final int year, month;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public HeatmapView(Context c, int year, int month, double[] values) {
            super(c);
            this.year = year;
            this.month = month;
            this.values = values;
        }

        @Override
        protected void onMeasure(int w, int h) {
            setMeasuredDimension(resolveSize(U.dp(360), w), resolveSize(U.dp(230), h));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            Calendar cal = Calendar.getInstance();
            cal.set(year, month, 1);
            int firstDow = cal.get(Calendar.DAY_OF_WEEK) - 1; // 0=周日
            int days = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
            double max = 1;
            for (double v : values) max = Math.max(max, v);
            float cell = Math.min(getWidth() / 8f, getHeight() / 7.5f);
            String[] dow = {"日", "一", "二", "三", "四", "五", "六"};
            paint.setTextSize(U.sp(10));
            paint.setTextAlign(Paint.Align.CENTER);
            for (int d = 0; d < 7; d++) {
                paint.setColor(Palette.sub);
                canvas.drawText(dow[d], U.dp(14) + cell * d + cell / 2f, U.dp(14), paint);
            }
            for (int day = 1; day <= days; day++) {
                int idx = firstDow + day - 1;
                int r = idx / 7, col = idx % 7;
                float x = U.dp(14) + cell * col;
                float y = U.dp(20) + cell * r;
                double v = day <= values.length ? values[day - 1] : 0;
                float alpha;
                if (v <= 0) alpha = 0.10f;
                else alpha = 0.25f + (float) (v / max) * 0.75f;
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Palette.primary);
                paint.setAlpha((int) (255 * alpha));
                RectF rect = new RectF(x + U.dp(2), y + U.dp(2), x + cell - U.dp(2), y + cell - U.dp(2));
                canvas.drawRoundRect(rect, U.dp(4), U.dp(4), paint);
                paint.setAlpha(255);
                paint.setColor(Palette.text);
                canvas.drawText(String.valueOf(day), x + cell / 2f, y + cell / 2f + U.dp(4), paint);
            }
        }
    }

    private ChartViews() {}
}
