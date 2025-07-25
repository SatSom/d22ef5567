package com.pec.cubes;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import android.os.Vibrator;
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


public class VolumeSplitFragment extends Fragment {


    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_volume_split, container, false);
        VerticalRangeSeekBar leftSlider = rootView.findViewById(R.id.leftSlider);
        VerticalRangeSeekBar rightSlider = rootView.findViewById(R.id.rightSlider);
        MaterialTextView leftSliderText = rootView.findViewById(R.id.leftSliderText);
        MaterialTextView rightSliderText = rootView.findViewById(R.id.rightSliderText);


        leftSlider.setProgress(6);
        leftSlider.setOnRangeChangedListener(new OnRangeChangedListener() {
            @Override
            public void onRangeChanged(RangeSeekBar view, float leftValue, float rightValue, boolean isFromUser) {
                leftSliderText.setText("" + (int) leftValue);
            }

            @Override
            public void onStartTrackingTouch(RangeSeekBar view, boolean isLeft) {
            }

            @Override
            public void onStopTrackingTouch(RangeSeekBar view, boolean isLeft) {
                Vibrator vibrator = getContext().getSystemService(Vibrator.class);
                vibrator.vibrate(75);
                int value = (int) (view.getLeftSeekBar().getProgress() *10);
                DeviceManager.getInstance().changeVolumeLeft(value);
            }
        });


        rightSlider.setProgress(6);
        rightSlider.setOnRangeChangedListener(new OnRangeChangedListener() {
            @Override
            public void onRangeChanged(RangeSeekBar view, float leftValue, float rightValue, boolean isFromUser) {
                rightSliderText.setText("" + (int) leftValue);
            }

            @Override
            public void onStartTrackingTouch(RangeSeekBar view, boolean isLeft) {
            }

            @Override
            public void onStopTrackingTouch(RangeSeekBar view, boolean isLeft) {
                Vibrator vibrator = getContext().getSystemService(Vibrator.class);
                vibrator.vibrate(75);
                int value = (int) (view.getLeftSeekBar().getProgress() *10);
                DeviceManager.getInstance().changeVolumeRight(value);
            }
        });




        return rootView;
    }




}