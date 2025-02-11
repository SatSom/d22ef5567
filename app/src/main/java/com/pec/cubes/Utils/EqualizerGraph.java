package com.pec.cubes.Utils;
import static java.lang.Math.max;
import static java.lang.Math.min;
import static java.lang.Math.round;

import android.content.*;
import android.graphics.*;

import android.os.Vibrator;
import android.util.AttributeSet;
import android.util.Log;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.textview.MaterialTextView;

public class EqualizerGraph extends View {
    private OnYChangeListener listenerY;
    private OnEndTouchListener endTouchListener;

    public void setOnYChangeListener(OnYChangeListener listenerY)
    {
        this.listenerY = listenerY;
    }
    public void setOnEndTouchListener(OnEndTouchListener endTouch)
    {
        this.endTouchListener = endTouch;
    }
    Paint mFillPaint, mStrokePaint, mPaintBack, mPaintColumn, mPaintProgress;
    Path path;
    PointF pointStart1, pointStart2, point1, point2, point3, pointEnd1, pointEnd2, pointBack1, pointBack2;
    GestureDetector detector;
    public PointF ctrl1, ctrl2, ctrl3, boundY;
    float c1X, c2X, c3X;

    Paint controlPaint;
    float RADIUS = 45;
    static final int strockWidth = 8;

    public int lowValue, midValue, highValue;
    public boolean changer = false;

    private OnTouchListener mGestureListener;



    public EqualizerGraph(Context context) {
        super(context);
        detector = new GestureDetector(context, listener);
        init();
    }

    public EqualizerGraph(Context context, AttributeSet attrs) {
        super(context, attrs);
        detector = new GestureDetector(context, listener);
        init();
    }

    public EqualizerGraph(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        detector = new GestureDetector(context, listener);
        init();
    }

    private void init(){
        controlPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        controlPaint.setColor(Color.parseColor("#4787E7"));

        mPaintColumn = new Paint(Paint.ANTI_ALIAS_FLAG);
        mPaintColumn.setColor(Color.parseColor("#3F4044"));

        mPaintProgress = new Paint(Paint.ANTI_ALIAS_FLAG);
        mPaintProgress.setColor(Color.parseColor("#4787E7"));

        mStrokePaint = new Paint();
        mFillPaint = new Paint();
        mPaintBack = new Paint();
        path = new Path();

        pointStart1 = new PointF(0, 400);
        pointStart2 = new PointF(0, 50);
        ctrl1 = new PointF(100, 50);
        ctrl2 = new PointF(300, 400);
        ctrl3 = new PointF(500, 50);
        point1 = new PointF(100, 50);
        point2 = new PointF(300, 400);
        point3 = new PointF(500, 50);
        pointEnd1 = new PointF(600, 50);
        pointEnd2 = new PointF(600, 400);
    }

    public float getC1() {
        return ctrl1.y;
    }


    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);


        c1X = w/8;
        c2X = w/2;
        c3X = w*7/8;

        boundY = new PointF(RADIUS, h - strockWidth - RADIUS);

        float height = boundY.y - boundY.x;

        lowValue = -lowValue + 5;
        midValue = -midValue + 5;
        highValue = -highValue + 5;

        int yPosition1 = (int) (lowValue * height / 9 + RADIUS);
        int yPosition2 = (int) (midValue * height / 9 + RADIUS);
        int yPosition3 = (int) (highValue * height / 9 + RADIUS);

        if(changer) return;

//        ctrl1 = new PointF(c1X, boundY.x + h/2);
//        ctrl2 = new PointF(c2X, boundY.y - h / 4);
//        ctrl3 = new PointF(c3X, boundY.x + h / 4);
        ctrl1 = new PointF(c1X, yPosition1);
        ctrl2 = new PointF(c2X, yPosition2);
        ctrl3 = new PointF(c3X, yPosition3);


        point1 = ctrl1;
        point2 = ctrl2;
        point3 = ctrl3;


        pointStart1 = new PointF(-strockWidth, h-strockWidth);
        pointStart2 = new PointF(-strockWidth, point1.y);

        pointEnd1 = new PointF(w+strockWidth, point3.y);
        pointEnd2 = new PointF(w+strockWidth, h-strockWidth);

        pointBack1 = new PointF(-strockWidth, h-strockWidth*1.5f);
        pointBack2 = new PointF(w+strockWidth, h-strockWidth*1.5f);
        changer = true;
    }


    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        path.rewind();
        mPaintColumn.setStyle(Paint.Style.STROKE);
        mPaintColumn.setStrokeCap(Paint.Cap.ROUND);
        mPaintColumn.setStrokeWidth(strockWidth*2);

        mPaintProgress.setStyle(Paint.Style.STROKE);
        mPaintProgress.setStrokeCap(Paint.Cap.ROUND);
        mPaintProgress.setStrokeWidth(strockWidth*2);

        mFillPaint.setStyle(Paint.Style.FILL);
        mFillPaint.setColor(Color.parseColor("#365A90"));
        mFillPaint.setAntiAlias(true);

        mStrokePaint.setStyle(Paint.Style.STROKE);
        mStrokePaint.setColor(Color.parseColor("#4787E7"));
        mStrokePaint.setStrokeWidth(strockWidth);
        mStrokePaint.setStrokeCap(Paint.Cap.ROUND);
        mStrokePaint.setAntiAlias(true);

        path.reset();

        canvas.drawLine(c1X,boundY.x-RADIUS/2-strockWidth, c1X, boundY.y, mPaintColumn);
        canvas.drawLine(c2X,boundY.x-RADIUS/2-strockWidth, c2X, boundY.y, mPaintColumn);
        canvas.drawLine(c3X,boundY.x-RADIUS/2-strockWidth, c3X, boundY.y, mPaintColumn);

        path.reset();

        path.moveTo(pointStart1.x, pointStart1.y);
        path.lineTo(pointStart2.x, pointStart2.y);
        path.lineTo(point1.x, point1.y);

        float mid = (point2.x - point1.x) / 2;

        path.cubicTo(point1.x + mid, point1.y + 0,point2.x - mid,
                point2.y + 0, point2.x, point2.y);

        path.cubicTo(point2.x + mid, point2.y + 0,point3.x - mid,
                point3.y + 0, point3.x, point3.y);

        path.lineTo(pointEnd1.x, pointEnd1.y);
        path.lineTo(pointEnd2.x, pointEnd2.y);
        path.close();
        canvas.drawPath(path, mFillPaint);
        canvas.drawPath(path, mStrokePaint);

        path.reset();

        canvas.drawLine(c1X,ctrl1.y, c1X, boundY.y+RADIUS-strockWidth, mPaintProgress);
        canvas.drawLine(c2X,ctrl2.y, c2X, boundY.y+RADIUS-strockWidth, mPaintProgress);
        canvas.drawLine(c3X,ctrl3.y, c3X, boundY.y+RADIUS-strockWidth, mPaintProgress);

        path.reset();
        mPaintBack.setStyle(Paint.Style.FILL);
        mPaintBack.setColor(Color.parseColor("#2F3237"));
        mPaintBack.setAntiAlias(true);

        path.moveTo(pointBack1.x, pointBack1.y);
        path.lineTo(pointBack2.x, pointBack2.y);
        path.lineTo(pointBack2.x, pointBack2.y+strockWidth*2);
        path.lineTo(pointBack1.x, pointBack1.y+strockWidth*2);
        path.close();
        canvas.drawPath(path, mPaintBack);

        path.reset();
        controlPaint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(ctrl1.x, ctrl1.y, RADIUS, controlPaint);
        canvas.drawCircle(ctrl2.x, ctrl2.y, RADIUS, controlPaint);
        canvas.drawCircle(ctrl3.x, ctrl3.y, RADIUS, controlPaint);
    }


    @Override
    public boolean onTouchEvent(MotionEvent event) {
        detector.onTouchEvent(event);

        if(event.getAction() == MotionEvent.ACTION_UP)
            endTouchListener.onEndTouchListener();

        return true;
    }


    GestureDetector.OnGestureListener listener = new GestureDetector.SimpleOnGestureListener() {
        PointF target;

        @Override
        public boolean onDown(MotionEvent e) {
            PointF[] targets = { ctrl1, ctrl2, ctrl3 };
            for (PointF t : targets) {
                if (Math.hypot(t.x - e.getX(), t.y - e.getY()) < RADIUS) {
                    target = t;
                    return true;
                }
            }
            target = null;
            return false;
        }


        @Override
        public boolean onScroll(@Nullable MotionEvent e1, @NonNull MotionEvent e2, float distanceX, float distanceY) {
            if (target == null) return false;

            float height = boundY.y - boundY.x - RADIUS;  // ارتفاع قابل حرکت
            float rawY = e2.getY(); // مقدار لمس شده
            int value;

            // **تنظیم مقدار نهایی با کنترل محدوده**
            if (rawY > boundY.y) {
                value = 10;  // حداقل مقدار اکولایزر
            } else if (rawY < boundY.x) {
                value = 0;  // حداکثر مقدار اکولایزر
            } else {
                value = (int) (10 * (rawY - RADIUS) / height);
            }

            int yPosition = (int) (value * height / 9 + RADIUS);

            if (target == ctrl1) {
                ctrl1.set(c1X, yPosition);
                pointStart2.y = yPosition;
                if (listenerY != null) {
                    listenerY.onYChanged(0, -value);
                }
            } else if (target == ctrl2) {
                ctrl2.set(c2X, yPosition);
                if (listenerY != null) {
                    listenerY.onYChanged(1, -value);
                }
            } else if (target == ctrl3) {
                ctrl3.set(c3X, yPosition);
                pointEnd1.y = yPosition;
                if (listenerY != null) {
                    listenerY.onYChanged(2, -value);
                }
            }

//            if(e2.getY() > boundY.y || e2.getY() < boundY.x)
//                return false;

            /*target.offset(-distanceX, -distanceY);
            if (target == ctrl1 ||target == ctrl2 || target == ctrl3) {
                float height = boundY.y - boundY.x  - RADIUS;

                if(target == ctrl1) {

                    int value = (int) (9 * (e2.getY() - RADIUS)/ height);
                    int yPosition = (int) (value * height / 9 + RADIUS);

                    ctrl1.set(c1X, yPosition);
                    pointStart2.y = yPosition;

                    if(listenerY != null)
                    {
                        listenerY.onYChanged(0, -value);
                    }
                }
                else if(target == ctrl2) {
                    int value = (int) (9 * (e2.getY() - RADIUS)/ height);
                    int yPosition = (int) (value * height / 9 + RADIUS);

                    ctrl2.set(c2X, yPosition);
                    if(listenerY != null)
                    {
                        listenerY.onYChanged(1, -value);
                    }
                }
                else if(target == ctrl3) {
                    int value = (int) (9 * (e2.getY() - RADIUS)/ height);
                    int yPosition = (int) (value * height / 9 + RADIUS);

                    ctrl3.set(c3X, yPosition);
                    pointEnd1.y = yPosition;

                    if(listenerY != null)
                    {
                        listenerY.onYChanged(2, -value);
                    }
                }

            }*/

            invalidate();
            return true;
        }

        @Override
        public boolean onFling(@Nullable MotionEvent e1, @NonNull MotionEvent e2, float velocityX, float velocityY) {
            return super.onFling(e1, e2, velocityX, velocityY);


        }
    };





}

