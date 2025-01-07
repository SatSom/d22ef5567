package com.pec.cubes.Utils;

import static android.graphics.Path.Direction.CW;

import android.content.*;
import android.graphics.*;

import androidx.annotation.Nullable;

import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;


public class CanvasView extends View {
    public Paint paint;
    public Path path;

    public float centerX, centerY, radius, startAngle, sweepAngle;

    public CanvasView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        paint = new Paint();
        path = new Path();
//        centerX = 550;
//        centerY = 750;
//        radius = 300;

        startAngle = -45;
        sweepAngle = 90;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.parseColor("#487BBC"));
        paint.setAntiAlias(true);
        path.reset();

        float a = centerX - (float) Math.sin(Math.toRadians(sweepAngle/2)) *radius ;
        float b = centerY - (float) Math.cos(Math.toRadians(sweepAngle/2)) *radius ;

        float c =  (float) Math.sin(Math.toRadians(sweepAngle/1.75)) *radius/1.0f ;
        float d =  (float) Math.cos(Math.toRadians(sweepAngle/1.75)) *radius/1.0f ;

        path.moveTo(a, b);

        path.quadTo(centerX - c, centerY -d, centerX, centerY );

        path.arcTo(centerX - radius, centerY - radius, centerX + radius,
                centerY + radius, startAngle, sweepAngle, true);

        path.quadTo(centerX+c, centerY-d,
        centerX, centerY);

        if(sweepAngle > 300) {
            canvas.drawCircle(centerX, centerY, radius, paint);
        } else {
            path.close();
            canvas.drawPath(path, paint);
        }


    }
}