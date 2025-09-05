package com.pec.cubes;


import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import android.os.Vibrator;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.google.android.material.slider.Slider;
import com.google.android.material.textview.MaterialTextView;
import com.jaygoo.widget.OnRangeChangedListener;
import com.jaygoo.widget.RangeSeekBar;
import com.jaygoo.widget.VerticalRangeSeekBar;
import com.pec.cubes.HA.DeviceManager;

import java.util.concurrent.CompletableFuture;


public class VolumeSplitFragment extends Fragment {

    private final String TAG = this.getClass().getName();

    private int leftValueV = -11, rightValueV = -11;

    private boolean leftAvailable, rightAvailable;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_volume_split, container, false);
        VerticalRangeSeekBar leftSlider = rootView.findViewById(R.id.leftSlider);
        VerticalRangeSeekBar rightSlider = rootView.findViewById(R.id.rightSlider);
        MaterialTextView leftSliderText = rootView.findViewById(R.id.leftSliderText);
        MaterialTextView rightSliderText = rootView.findViewById(R.id.rightSliderText);

        // Default UI
        leftValueV = DeviceManager.getInstance().getVolumeHA_left();
        leftAvailable = leftValueV > -1;
        if (leftAvailable)
        {
            fadeIn(leftSlider);
            fadeIn(leftSliderText);

            leftSlider.setProgress(leftValueV);
            leftSliderText.setText(String.valueOf(leftValueV));
        }
        else {
            fadeOut(leftSlider);
            fadeOut(leftSliderText);

            leftSlider.setEnabled(false);
            leftSlider.setProgress(1);
            leftSliderText.setText("");
        }
        Log.i(TAG, "sp volume HA left: " + leftValueV);

        rightValueV = DeviceManager.getInstance().getVolumeHA_right();
        rightAvailable = rightValueV > -1;
        if (rightAvailable)
        {
            fadeIn(rightSlider);
            fadeIn(rightSliderText);

            rightSlider.setProgress(rightValueV);
            rightSliderText.setText(String.valueOf(rightValueV));
        }
        else {
            fadeOut(rightSlider);
            fadeOut(rightSliderText);

            rightSlider.setEnabled(false);
            rightSlider.setProgress(1);
            rightSliderText.setText("");
        }
        Log.i(TAG, "sp volume HA right: " + rightValueV);


        leftSlider.setOnRangeChangedListener(new OnRangeChangedListener() {
            @Override
            public void onRangeChanged(RangeSeekBar view, float leftValue, float rightValue, boolean isFromUser) {
                if (!isFromUser) return;
                leftSliderText.setText(""+(int) leftValue);
            }

            @Override
            public void onStartTrackingTouch(RangeSeekBar view, boolean isLeft) {
            }

            @Override
            public void onStopTrackingTouch(RangeSeekBar view, boolean isLeft) {

                Vibrator vibrator = getContext().getSystemService(Vibrator.class);
                vibrator.vibrate(75);
                int value = (int) view.getLeftSeekBar().getProgress();
//                setLeftVolumeInGlobal(value);
//                DeviceManager.getInstance().changeVolumeLeft(value);
                DeviceManager.getInstance().setVolumeHA_left(value);
            }
        });

        rightSlider.setOnRangeChangedListener(new OnRangeChangedListener() {
            @Override
            public void onRangeChanged(RangeSeekBar view, float leftValue, float rightValue, boolean isFromUser) {
                if (!isFromUser) return;
                rightSliderText.setText(""+(int) leftValue);
            }

            @Override
            public void onStartTrackingTouch(RangeSeekBar view, boolean isLeft) {
            }

            @Override
            public void onStopTrackingTouch(RangeSeekBar view, boolean isLeft) {
                Vibrator vibrator = getContext().getSystemService(Vibrator.class);
                vibrator.vibrate(75);
                int value = (int) view.getLeftSeekBar().getProgress();
//                setRightVolumeInGlobal(value);
//                DeviceManager.getInstance().changeVolumeRight(value);
                DeviceManager.getInstance().setVolumeHA_right(value);
            }
        });




        return rootView;
    }

    private void fadeIn(View view) {
        view.animate()
                .alpha(1f)
                .setDuration(250)
                .start();
    }

    private void fadeOut(View view) {
        view.animate()
                .alpha(0.5f)
                .setDuration(250)
                .start();
    }

    private void setLeftVolumeInGlobal(int value)
    {
        ((GlobalClass) this.getActivity().getApplication()).setLeftVolume(value);
    }
    private void setRightVolumeInGlobal(int value)
    {
        ((GlobalClass) this.getActivity().getApplication()).setRightVolume(value);
    }
}