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

import java.util.ArrayList;
import java.util.List;

public class RankBarChartView extends View {
    private final List<AppItem> items = new ArrayList<>();
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rankPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private final int[] palette = new int[]{
        0xFF7635DC, 0xFF00A76F, 0xFF00B8D9, 0xFFFFAB00, 0xFFFF5630
    };

    public RankBarChartView(Context context) {
        super(context);
        init(context);
    }

    public RankBarChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context context) {
        float density = context.getResources().getDisplayMetrics().density;
        textPaint.setColor(ContextCompat.getColor(context, R.color.aso_on_surface));
        textPaint.setTextSize(12f * density);

        rankPaint.setColor(ContextCompat.getColor(context, R.color.aso_on_surface_variant));
        rankPaint.setTextSize(11f * density);

        trackPaint.setColor(0x22919EAB);
    }

    public void setApps(List<AppItem> apps) {
        items.clear();
        if (apps != null) {
            for (int i = 0; i < Math.min(5, apps.size()); i++) {
                items.add(apps.get(i));
            }
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (items.isEmpty()) return;

        float width = getWidth();
        float height = getHeight();
        float density = getResources().getDisplayMetrics().density;
        float padding = 10f * density;
        float rowHeight = (height - padding * 2f) / items.size();
        float labelWidth = width * 0.42f;
        float barStartX = labelWidth + 8f * density;
        float barMaxWidth = Math.max(40f, width - barStartX - padding);

        for (int i = 0; i < items.size(); i++) {
            AppItem app = items.get(i);
            float centerY = padding + i * rowHeight + rowHeight * 0.5f;

            String title = app.getTitle() != null ? app.getTitle() : "App";
            if (title.length() > 16) title = title.substring(0, 15) + "…";
            String label = "#" + (i + 1) + " " + title;
            canvas.drawText(label, padding, centerY + 4f * density, textPaint);

            float barTop = centerY - 7f * density;
            float barBottom = centerY + 7f * density;
            rect.set(barStartX, barTop, barStartX + barMaxWidth, barBottom);
            canvas.drawRoundRect(rect, 7f * density, 7f * density, trackPaint);

            // Top rank gets fullest momentum bar (#1 = 100%, #5 = 60%)
            float fraction = Math.max(0.35f, 1.0f - (i * 0.12f));
            barPaint.setColor(palette[i % palette.length]);
            rect.set(barStartX, barTop, barStartX + barMaxWidth * fraction, barBottom);
            canvas.drawRoundRect(rect, 7f * density, 7f * density, barPaint);
        }
    }
}
