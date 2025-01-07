package com.pec.cubes.Utils;

import android.content.Context;
import android.util.Log;
import android.view.GestureDetector;
import android.view.GestureDetector.SimpleOnGestureListener;
import android.view.MotionEvent;
import android.view.View;
import android.view.View.OnTouchListener;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class OnSwipeTouchListener implements OnTouchListener {

    private final GestureDetector gestureDetector;

    public OnSwipeTouchListener (Context ctx){
        gestureDetector = new GestureDetector(ctx, new GestureListener());
    }

    @Override
    public boolean onTouch(View v, MotionEvent event) {
//        return gestureDetector.onTouchEvent(event);
//        return event.getAction() == MotionEvent.ACTION_MOVE;

        if (event.getAction() == MotionEvent.ACTION_UP)
            onEndSwipe();

        return gestureDetector.onTouchEvent(event);
    }


    private OnEndSwipeListener endSwipeListener;
    public void setOnEndSwipeListener(OnEndSwipeListener endTouch)
    {
        this.endSwipeListener = endTouch;
    }




    private final class GestureListener extends SimpleOnGestureListener {

        private static final int SWIPE_THRESHOLD = 45;
        private static final int SWIPE_VELOCITY_THRESHOLD = 100;
        private static final String DEBUG_TAG = "mymy";

        float diffY = 0;
        float diffY0 = 0;
        private int dd = 100;
        private String mode = "level";
        private float dy = 0;
        private float dx = 0;
//        private float angle;

        @Override
        public boolean onDown(MotionEvent e) {
            dd = 100;
            mode = "level";
            dy = 0;
            dx = 0;

            return true;
        }



        @Override
        public boolean onScroll(MotionEvent e1, MotionEvent e2, float distanceX, float distanceY) {
            float angle = (float) Math.toDegrees(Math.atan2(e1.getY() - e2.getY(), e2.getX() - e1.getX()));

            /*if (angle > -45 && angle <= 45) {
                Log.d(DEBUG_TAG, "Right to Left swipe performed");
                return true;
            }

            if (angle >= 135 && angle < 180 || angle < -135 && angle > -180) {
                Log.d(DEBUG_TAG, "Left to Right swipe performed");
                return true;
            }*/

            if(mode == "level")
            {
                dy = e1.getY();
                diffY = dy - e2.getY();
                diffY0 = e1.getY() - e2.getY();
            }

            if (angle < -45 && angle >= -135 && mode == "level") {
                mode = "2Bottom";
            }
            if (angle > 45 && angle <= 135 && mode == "level") {
                mode = "2Top";
            }

            if(mode == "2Bottom" && e1.getY() - e2.getY() > diffY0) {
                dy = e2.getY();
                dd = 100;
                mode = "2Top";
            }

            if(mode == "2Top" && e1.getY() - e2.getY() <= diffY0) {
                dy = e2.getY();
                dd = 100;
                mode = "2Bottom";
            }

//            Log.d(DEBUG_TAG, mode);
/*
//            if (angle < -45 && angle >= -135) { // 2Bottom
                if(e1.getY() - e2.getY() <= diffY0) {
                    mode = "2Bottom";
                    Log.d(DEBUG_TAG, mode +"  normal bottom");
                }
                else {
                    if (mode == "2Bottom") {
                        dy = e2.getY();
                        dd = 100;
                    }
                    mode = "2Top";
                    Log.d(DEBUG_TAG, mode +"  bottom -> top");
                }
//                Log.d(DEBUG_TAG, mode +"  |||  " + diffY);
//            }

//            if (angle > 45 && angle <= 135) { // 2Top
                if(e1.getY() - e2.getY() > diffY0) {
                    mode = "2Top";
                    Log.d(DEBUG_TAG, mode +"  normal top");
                }
                else {
                    if (mode == "2Top") {
                        dy = e2.getY();
                        dd = 100;
                    }
                    mode = "2Bottom";
                    Log.d(DEBUG_TAG, mode +"  top -> bottom");
                }
//            }
*/
            diffY = dy - e2.getY();
            diffY0 = e1.getY() - e2.getY();

            if (mode == "2Bottom" && Math.abs(diffY) > dd) {
                dd += SWIPE_THRESHOLD;
                onSwipeBottom();
                return true;
            }

            if (mode == "2Top" && Math.abs(diffY) > dd) {
                dd += SWIPE_THRESHOLD;
                onSwipeTop();
                return true;
            }



            if (e1.getAction() == MotionEvent.ACTION_UP || e2.getAction() == MotionEvent.ACTION_UP) {
                Log.d("mymy", "hooooooooooooooooyee");
            }




            return false;
        }


        /*@Override
        public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
            boolean result = false;
//            if(velocityY > SWIPE_VELOCITY_THRESHOLD)
//                velocityOK = true;
//            else velocityOK = false;

            Log.d(DEBUG_TAG, "e1Y: " + e1.getY() + ",  e2Y: " + e2.getY() + ", dY: " + velocityY);

            try {
                float diffY = e2.getY() - e1.getY();
                float diffX = e2.getX() - e1.getX();
                if (Math.abs(diffX) > Math.abs(diffY)) {
                    if (Math.abs(diffX) > SWIPE_THRESHOLD && Math.abs(velocityX) > SWIPE_VELOCITY_THRESHOLD) {
                        if (diffX > 0) {
                            onSwipeRight();
                        } else {
                            onSwipeLeft();
                        }
                        result = true;
                    }
                }
                else if (Math.abs(diffY) > SWIPE_THRESHOLD && Math.abs(velocityY) > SWIPE_VELOCITY_THRESHOLD) {
                    if (diffY > 0) {
                        velocityOK = true;
                    } else {
                        velocityOK = true;
                    }
                    result = true;
                }
                else velocityOK = false;
            } catch (Exception exception) {
                exception.printStackTrace();
            }
            return result;
        }*/
    }

    public void onSwipeRight() {
    }

    public void onSwipeLeft() {
    }

    public void onSwipeTop() {
    }

    public void onSwipeBottom() {
    }


    public void onEndSwipe() {
    }
}