package com.pec.cubes;

import android.annotation.SuppressLint;
import android.content.*;
import android.graphics.*;
import android.os.Bundle;

import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Observer;

import android.os.Vibrator;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textview.MaterialTextView;
import com.pec.cubes.Utils.CanvasView;
import com.pec.cubes.Utils.OnSwipeTouchListener;

import java.util.Arrays;
import java.util.stream.IntStream;
import android.view.View.OnTouchListener;



public class MicDirectionFragment extends Fragment {

    MaterialButton circleBtn1, circleBtn2;
    MaterialTextView angleDegreeText;
    ConstraintLayout circles;
    private float centerX, centerY;
    private float lastTouchX, lastTouchY;
    private float radius = 300f;

    private double angle1, angle2;
    private int angleHearing;

    public void OpenEnv(boolean open) {
//        if(open)
//        updateCanvas();
        /*centerX = (float) circles.getWidth() / 2 + circles.getX() - (float) circleBtn1.getWidth()/2;
        centerY = (float) circles.getHeight() / 2 + circles.getY() - (float) circleBtn1.getWidth()/2;

        radius = (float) circles.getHeight() / 2;
        int halfAngleHearing = angleHearing/2-5;
        setTranslation(circleBtn1, Math.toRadians(halfAngleHearing-90));
        setTranslation(circleBtn2, Math.toRadians(270-halfAngleHearing));

//            angle1 = -Math.toRadians(40);
//            angle2 = Math.PI - angle1;
//            setTranslation(circleBtn1, angle1);
//            setTranslation(circleBtn2, angle2);

        updateCanvas();*/
//        if(open)
//        {
//            Toast.makeText(getContext(), "open", Toast.LENGTH_SHORT);
//            canvasView.centerY -= 40;
//        }
//        else canvasView.centerY += 40;

    }

    private CanvasView canvasView;



    @SuppressLint("MissingInflatedId")
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_mic_direction, container, false);

        canvasView = rootView.findViewById(R.id.canvas_view);

        circleBtn1 = rootView.findViewById(R.id.circleOne);
        circleBtn2 = rootView.findViewById(R.id.circletwo);
        angleDegreeText = rootView.findViewById(R.id.angleText);
        circles = rootView.findViewById(R.id.circles);

        ImageView circlesImage = rootView.findViewById(R.id.circlesShape);
        angleHearing = ((GlobalClass) this.getActivity().getApplication()).getHearingAngle();
        circlesImage.setOnTouchListener(new OnSwipeTouchListener(getContext()) {
            public void onSwipeTop() {
                angleHearing -= 25;
                if(angleHearing < 25) {
                    angleHearing += 25;
                    return;
                }

                int halfAngleHearing = angleHearing/2;
                setTranslation(circleBtn1, Math.toRadians(halfAngleHearing-90));
                setTranslation(circleBtn2, Math.toRadians(270-halfAngleHearing));

                updateCanvas();
            }
            public void onSwipeBottom() {
                angleHearing += 15;
                if(angleHearing >= 350) {
                    angleHearing -= 15;
                    return;
                }

                int halfAngleHearing = angleHearing/2;

                setTranslation(circleBtn1, Math.toRadians(halfAngleHearing-90));
                setTranslation(circleBtn2, Math.toRadians(270-halfAngleHearing));
                updateCanvas();
            }

            public void onEndSwipe() {
                Vibrator vibrator = getContext().getSystemService(Vibrator.class);
                vibrator.vibrate(75);
            }

        });




        rootView.post(() -> {
            centerX = (float) circles.getWidth() / 2 + circles.getX() - (float) circleBtn1.getWidth()/2;
            centerY = (float) circles.getHeight() / 2 + circles.getY() - (float) circleBtn1.getWidth()/2;

            radius = (float) circles.getHeight() / 2;
            int halfAngleHearing = angleHearing/2-5;
            setTranslation(circleBtn1, Math.toRadians(halfAngleHearing-90));
            setTranslation(circleBtn2, Math.toRadians(270-halfAngleHearing));

//            angle1 = -Math.toRadians(40);
//            angle2 = Math.PI - angle1;
//            setTranslation(circleBtn1, angle1);
//            setTranslation(circleBtn2, angle2);

            updateCanvas();
        });


        touchListener(circleBtn1);
        touchListener(circleBtn2);

        return rootView;
    }

    private void updateCanvas() {
        canvasView.centerX = (float) circles.getWidth() / 2 + circles.getX() - (float) circleBtn1.getWidth()/3f;
        canvasView.centerY = (float) circles.getHeight() / 2 + circles.getY() - (float) circleBtn1.getWidth()/10f;
        canvasView.radius = radius;

        double _angle1 = (Math.toDegrees(angle1) + 360) % 360;
        double _angle2 = (Math.toDegrees(angle2) + 360) % 360;
        int angles = (int) (_angle1 - _angle2);

        if(_angle1 < _angle2) {
            angles = 360 + angles;
        }

        int angleArray[] = {20, 40, 60, 80, 100, 120, 140, 160, 180,
                200, 220, 240, 260, 280, 300, 320, 340, 360};
        int array[] = {20, 40, 60, 80, 100, 120, 140, 160, 180,
                200, 220, 240, 260, 280, 300, 320, 340, 360};
        int subtractor = angles;

        Arrays.setAll(array, i -> array[i] - subtractor);

        int index = IntStream.range(0, array.length)
                .filter(i -> array[i] > 0)
                .reduce((i, j) -> array[i] < array[j] ? i : j)
                .orElse(17);

        int sweepAngle = angleArray[index];
        double startAngle = -90 - sweepAngle /2 ;

        angleDegreeText.setText(sweepAngle + "\u00B0");

        angleHearing = sweepAngle;
        ((GlobalClass) this.getActivity().getApplication()).setHearingAngle(angleHearing);


        canvasView.startAngle = (float) startAngle;
        canvasView.sweepAngle = sweepAngle;
        canvasView.invalidate();
    }


    private void touchListener(View view) {
        view.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {

                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        lastTouchX = event.getX();
                        lastTouchY = event.getY();
                        break;
                    case MotionEvent.ACTION_MOVE:
                        float dx = event.getRawX() - centerX;
                        float dy = event.getRawY() - centerY*2;

                        double angle = Math.atan2(dy, dx);

                        if (view == circleBtn1) {
                            if(angle > -Math.PI/2 && angle < Math.PI/2) {
                                setTranslation(circleBtn2, Math.PI - angle);
                            } else
                                break;
                        }
                        else if (view == circleBtn2) {
                            if(angle < -Math.PI/2 || angle > Math.PI/2) {
                                setTranslation(circleBtn1, Math.PI - angle);
                            } else
                                break;
                        }

                        setTranslation(view, angle);
                        updateCanvas();

                        break;

                    case MotionEvent.ACTION_UP:
                        Vibrator vibrator = getContext().getSystemService(Vibrator.class);
                        vibrator.vibrate(75);
                        break;
                }
                return true;
            }
        });
    }


    private void setTranslation(View view, double angle) {
        float newX = radius * (float)Math.cos(angle);
        float newY = radius * (float)Math.sin(angle);

        if (view == circleBtn1) {
            angle1 = angle;
        } else if (view == circleBtn2) {
            angle2 = angle;
        }

//        Log.d("mymy", "anf: " + Math.toDegrees(angle));
        newX += centerX;
        newY += centerY;

        view.setX(newX);
        view.setY(newY);
    }






}