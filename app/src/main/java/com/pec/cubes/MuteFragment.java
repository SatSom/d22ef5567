package com.pec.cubes;

import static com.pec.cubes.R.*;

import android.content.res.Configuration;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import android.os.Vibrator;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Display;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.google.android.material.slider.Slider;
import com.google.android.material.textview.MaterialTextView;
import com.jaygoo.widget.OnRangeChangedListener;
import com.jaygoo.widget.RangeSeekBar;
import com.jaygoo.widget.VerticalRangeSeekBar;
import com.jaygoo.widget.VerticalSeekBar;
import com.pec.cubes.HA.DeviceManager;


public class MuteFragment extends Fragment {


    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_mute, container, false);
        VerticalRangeSeekBar volumeSlider = rootView.findViewById(R.id.slider);
        MaterialTextView sliderValueText = rootView.findViewById(R.id.volumeText);

        volumeSlider.setProgress(6);
        volumeSlider.setOnRangeChangedListener(new OnRangeChangedListener() {
            @Override
            public void onRangeChanged(RangeSeekBar view, float leftValue, float rightValue, boolean isFromUser) {
                sliderValueText.setText("" + (int) leftValue);
            }

            @Override
            public void onStartTrackingTouch(RangeSeekBar view, boolean isLeft) {
            }

            @Override
            public void onStopTrackingTouch(RangeSeekBar view, boolean isLeft) {

                Vibrator vibrator = getContext().getSystemService(Vibrator.class);
                vibrator.vibrate(75);
                int value = (int) (view.getLeftSeekBar().getProgress() *10);
                DeviceManager.getInstance().changeVolumes(value);
            }
        });
//        volumeSlider.addOnChangeListener(new Slider.OnChangeListener() {
//            @Override
//            public void onValueChange(@NonNull Slider slider, float value, boolean fromUser) {
//                sliderValueText.setText("" + (int) value);
//            }
//        });


        return rootView;
    }




}