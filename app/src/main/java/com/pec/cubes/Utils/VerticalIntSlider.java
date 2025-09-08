package com.pec.cubes.Utils;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import com.pec.cubes.R;

public class VerticalIntSlider extends View {

    private int min = 1;
    private int max = 10;
    private int value = 1;

    private int trackColor = 0xFFCCCCCC;
    private int progressColor = 0xFF3F51B5;
    private int thumbColor = 0xFF3F51B5;
    private int textColor = 0xFF444444;

    private float trackWidthPx = dp(4);
    private float thumbRadiusPx = dp(12);

    private boolean showTicks = true;
    private boolean showNumbers = true;

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Rect textBounds = new Rect();

    private float contentTop;
    private float contentBottom;
    private float centerX;

    public interface OnValueChangeListener {
        /** وقتی کاربر انگشت گذاشت (شروع درگ) */
        void onStartTrackingTouch(VerticalIntSlider view);

        /** هر بار که کاربر در حال کشیدن است (یا مقدار برنامه‌وار عوض شود) */
        void onValueChanging(VerticalIntSlider view, int value, boolean fromUser);

        /** وقتی کاربر انگشت را برداشت (پایان تعامل) */
        void onValueChangeFinished(VerticalIntSlider view, int value);
    }


    private OnValueChangeListener listener;

    public VerticalIntSlider(Context context) {
        super(context);
        init(null);
    }

    public VerticalIntSlider(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(attrs);
    }

    public VerticalIntSlider(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(attrs);
    }

    private void init(@Nullable AttributeSet attrs) {
        if (attrs != null) {
            TypedArray a = getContext().obtainStyledAttributes(attrs, R.styleable.VerticalIntSlider);
            min = a.getInt(R.styleable.VerticalIntSlider_vis_min, min);
            max = a.getInt(R.styleable.VerticalIntSlider_vis_max, max);
            trackColor = a.getColor(R.styleable.VerticalIntSlider_vis_trackColor, trackColor);
            progressColor = a.getColor(R.styleable.VerticalIntSlider_vis_progressColor, progressColor);
            thumbColor = a.getColor(R.styleable.VerticalIntSlider_vis_thumbColor, thumbColor);
            textColor = a.getColor(R.styleable.VerticalIntSlider_vis_textColor, textColor);
            trackWidthPx = a.getDimension(R.styleable.VerticalIntSlider_vis_trackWidth, trackWidthPx);
            thumbRadiusPx = a.getDimension(R.styleable.VerticalIntSlider_vis_thumbRadius, thumbRadiusPx);
            showTicks = a.getBoolean(R.styleable.VerticalIntSlider_vis_showTicks, true);
            showNumbers = a.getBoolean(R.styleable.VerticalIntSlider_vis_showNumbers, true);
            a.recycle();
        }

        if (min >= max) { max = min + 1; }
        value = clamp(value, min, max);

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        trackPaint.setStrokeWidth(trackWidthPx);
        trackPaint.setColor(trackColor);

        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);
        progressPaint.setStrokeWidth(trackWidthPx);
        progressPaint.setColor(progressColor);

        thumbPaint.setStyle(Paint.Style.FILL);
        thumbPaint.setColor(thumbColor);

        textPaint.setTextSize(sp(12));
        textPaint.setColor(textColor);

        tickPaint.setStyle(Paint.Style.STROKE);
        tickPaint.setStrokeWidth(dp(1));
        tickPaint.setColor(textColor);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        float paddingTop = getPaddingTop();
        float paddingBottom = getPaddingBottom();

        // کمی حاشیه برای اعداد
        float textSpace = showNumbers ? dp(12) : 0f;

        contentTop = paddingTop + textSpace;
        contentBottom = h - paddingBottom - textSpace;

        // محور عمودی وسط ویو
        centerX = w / 2f;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        // خط اصلی
        canvas.drawLine(centerX, contentTop, centerX, contentBottom, trackPaint);

        // پیشروی از پایین تا موقعیت مقدار فعلی
        float thumbCy = valueToY(value);
        canvas.drawLine(centerX, contentBottom, centerX, thumbCy, progressPaint);

        // تیک‌ها و شماره‌ها
        if (showTicks || showNumbers) {
            int steps = (max - min);
            for (int i = 0; i <= steps; i++) {
                int v = min + i;
                float y = valueToY(v);
                if (showTicks) {
                    float half = dp(6);
                    canvas.drawLine(centerX - half, y, centerX + half, y, tickPaint);
                }
                if (showNumbers) {
                    String txt = String.valueOf(v);
                    textPaint.getTextBounds(txt, 0, txt.length(), textBounds);
                    float tx = centerX + dp(10);
                    float ty = y + (textBounds.height() / 2f);
                    canvas.drawText(txt, tx, ty, textPaint);
                }
            }
        }

        // Thumb دایره‌ای
        canvas.drawCircle(centerX, thumbCy, thumbRadiusPx, thumbPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                getParent().requestDisallowInterceptTouchEvent(true);
                if (listener != null) listener.onStartTrackingTouch(this);
                updateFromTouch(event.getY(), true);
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                updateFromTouch(event.getY(), true);
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                int v = yToValue(event.getY());
                setValueInternal(v, true);
                if (listener != null) listener.onValueChangeFinished(this, value);
                getParent().requestDisallowInterceptTouchEvent(false);
                return true;
            }
        }
        return super.onTouchEvent(event);
    }


    private void updateFromTouch(float y, boolean fromUser) {
        int v = yToValue(y);
        if (setValueInternal(v, fromUser) && listener != null) {
            listener.onValueChanging(this, value, fromUser);
        }
    }

    private int yToValue(float y) {
        // نگاشت Y (پایین=حداکثر، بالا=حداقل) به مقدار صحیح
        float clampedY = clamp(y, contentTop, contentBottom);
        float fraction = (contentBottom - clampedY) / (contentBottom - contentTop); // 0..1 از پایین به بالا
        float exact = min + fraction * (max - min); // پیوسته
        int snapped = Math.round(exact);            // فقط اعداد صحیح
        return clamp(snapped, min, max);
    }

    private float valueToY(int v) {
        float t = (v - min) / (float) (max - min); // 0..1 (min پایین، max بالا)
        // ولی روی محور عمودی ما پایین=0، بالا=1 -> Y برعکس
        return contentBottom - t * (contentBottom - contentTop);
    }

    private boolean setValueInternal(int newVal, boolean fromUser) {
        newVal = clamp(newVal, min, max);
        if (this.value != newVal) {
            this.value = newVal;
            invalidate();
            return true;
        }
        return false;
    }

    // --- API عمومی

    public void setOnValueChangeListener(OnValueChangeListener l) {
        this.listener = l;
    }

    public int getValue() {
        return value;
    }

    public void setValue(int v) {
        if (setValueInternal(v, false) && listener != null) {
            listener.onValueChanging(this, value, false);
        }
    }

    public void setRange(int min, int max) {
        if (min >= max) throw new IllegalArgumentException("min must be < max");
        this.min = min;
        this.max = max;
        value = clamp(value, min, max);
        requestLayout();
        invalidate();
    }

    public void setColors(int track, int progress, int thumb, int text) {
        this.trackColor = track;
        this.progressColor = progress;
        this.thumbColor = thumb;
        this.textColor = text;
        trackPaint.setColor(trackColor);
        progressPaint.setColor(progressColor);
        thumbPaint.setColor(thumbColor);
        textPaint.setColor(textColor);
        invalidate();
    }

    public void setThumbRadiusPx(float rPx) {
        this.thumbRadiusPx = rPx;
        invalidate();
    }

    public void setTrackWidthPx(float wPx) {
        this.trackWidthPx = wPx;
        trackPaint.setStrokeWidth(wPx);
        progressPaint.setStrokeWidth(wPx);
        invalidate();
    }

    public void setShowTicks(boolean show) {
        this.showTicks = show;
        invalidate();
    }

    public void setShowNumbers(boolean show) {
        this.showNumbers = show;
        requestLayout();
        invalidate();
    }

    // --- Utils
    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }
    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }
    private float sp(float v) {
        return v * getResources().getDisplayMetrics().scaledDensity;
    }
}

