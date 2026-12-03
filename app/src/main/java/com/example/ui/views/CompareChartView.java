package com.example.ui.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.R;
import com.example.model.AppItem;
import com.example.util.FormatUtils;

public class CompareChartView extends View {
    private AppItem appA;
    private AppItem appB;

    private final Paint paintA = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintB = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    public CompareChartView(Context context) {
        super(context);
        init(context);
    }

    public CompareChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context context) {
        float d = context.getResources().getDisplayMetrics().density;
        paintA.setColor(0xFF7635DC);
        paintB.setColor(0xFF00A76F);
        trackPaint.setColor(0x22919EAB);

        labelPaint.setColor(ContextCompat.getColor(context, R.color.aso_on_surface));
        labelPaint.setTextSize(12f * d);
        valuePaint.setColor(ContextCompat.getColor(context, R.color.aso_on_surface_variant));
        valuePaint.setTextSize(11f * d);
    }

    public void setApps(AppItem a, AppItem b) {
        this.appA = a;
        this.appB = b;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (appA == null || appB == null) return;

        float d = getResources().getDisplayMetrics().density;
        float pad = 12f * d;
        float w = getWidth() - pad * 2f;
        float h = getHeight();
        float sectionH = (h - pad * 2f) / 3f;

        drawComparisonRow(canvas, "User Rating",
            (float) (appA.getRating() / 5.0),
            (float) (appB.getRating() / 5.0),
            String.format("%.1f ★", appA.getRating()),
            String.format("%.1f ★", appB.getRating()),
            pad, pad, w, sectionH, d);

        float maxRev = Math.max(1f, (float) Math.max(appA.getReviewCount(), appB.getReviewCount()));
        drawComparisonRow(canvas, "Review Volume",
            (float) Math.log10(Math.max(10, appA.getReviewCount())) / (float) Math.log10(Math.max(100, maxRev)),
            (float) Math.log10(Math.max(10, appB.getReviewCount())) / (float) Math.log10(Math.max(100, maxRev)),
            FormatUtils.formatCompactNumber(appA.getReviewCount()),
            FormatUtils.formatCompactNumber(appB.getReviewCount()),
            pad, pad + sectionH, w, sectionH, d);

        long maxLang = Math.max(1, Math.max(appA.getLanguagesCount(), appB.getLanguagesCount()));
        drawComparisonRow(canvas, "Languages Supported",
            appA.getLanguagesCount() / (float) maxLang,
            appB.getLanguagesCount() / (float) maxLang,
            appA.getLanguagesCount() + " langs",
            appB.getLanguagesCount() + " langs",
            pad, pad + sectionH * 2f, w, sectionH, d);
    }

    private void drawComparisonRow(
        Canvas canvas, String metric,
        float fracA, float fracB,
        String textA, String textB,
        float left, float top, float width, float height, float d
    ) {
        float safeA = Math.max(0.08f, Math.min(1f, fracA));
        float safeB = Math.max(0.08f, Math.min(1f, fracB));
        float barAreaW = width - 92f * d;

        canvas.drawText(metric, left, top + 14f * d, labelPaint);

        float barATop = top + 22f * d;
        rect.set(left, barATop, left + barAreaW, barATop + 8f * d);
        canvas.drawRoundRect(rect, 4f * d, 4f * d, trackPaint);
        rect.set(left, barATop, left + barAreaW * safeA, barATop + 8f * d);
        canvas.drawRoundRect(rect, 4f * d, 4f * d, paintA);
        canvas.drawText(textA, left + barAreaW + 8f * d, barATop + 8f * d, valuePaint);

        float barBTop = top + 34f * d;
        rect.set(left, barBTop, left + barAreaW, barBTop + 8f * d);
        canvas.drawRoundRect(rect, 4f * d, 4f * d, trackPaint);
        rect.set(left, barBTop, left + barAreaW * safeB, barBTop + 8f * d);
        canvas.drawRoundRect(rect, 4f * d, 4f * d, paintB);
        canvas.drawText(textB, left + barAreaW + 8f * d, barBTop + 8f * d, valuePaint);
    }
}
