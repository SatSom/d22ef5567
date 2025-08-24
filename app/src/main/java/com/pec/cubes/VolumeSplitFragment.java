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

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_volume_split, container, false);
        VerticalRangeSeekBar leftSlider = rootView.findViewById(R.id.leftSlider);
        VerticalRangeSeekBar rightSlider = rootView.findViewById(R.id.rightSlider);
        MaterialTextView leftSliderText = rootView.findViewById(R.id.leftSliderText);
        MaterialTextView rightSliderText = rootView.findViewById(R.id.rightSliderText);

        CompletableFuture<Integer> volumeRightValue = DeviceManager.getInstance().getVolumeRight();
        CompletableFuture<Integer> volumeLeftValue = DeviceManager.getInstance().getVolumeLeft();

        // Default UI
        leftSlider.setProgress(((GlobalClass) this.getActivity().getApplication()).getLeftVolume());
        leftSliderText.setText(String.valueOf(((GlobalClass) this.getActivity().getApplication()).getLeftVolume()));

        rightSlider.setProgress(((GlobalClass) this.getActivity().getApplication()).getRightVolume());
        rightSliderText.setText(String.valueOf(((GlobalClass) this.getActivity().getApplication()).getRightVolume()));
        // Default UI.

        volumeLeftValue
                .thenAcceptAsync(val -> {

                    if (!isAdded() || getView() == null) return;   // جلوگیری از کرش وقتی ویو نابود شده
                    leftSlider.setEnabled(true);
                    fadeIn(leftSlider);
                    fadeIn(leftSliderText);
                    Log.d(TAG, "left val: " + val);
                    leftSlider.setProgress(val);
                    leftSliderText.setText("" + val+"");

                }, androidx.core.content.ContextCompat.getMainExecutor(requireContext()))
                .exceptionally(e -> {

                    Log.v(TAG, "left error " + e);

                    fadeOut(leftSlider);
                    fadeOut(leftSliderText);
                    leftSlider.setEnabled(false);
                    leftSlider.setProgress(1);
                    leftSliderText.setText("" + 1+"");
                    return null;
                });

        leftSlider.setOnRangeChangedListener(new OnRangeChangedListener() {
            @Override
            public void onRangeChanged(RangeSeekBar view, float leftValue, float rightValue, boolean isFromUser) {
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
                setLeftVolumeInGlobal(value);
                DeviceManager.getInstance().changeVolumeLeft(value);
            }
        });

        volumeRightValue
                .thenAcceptAsync(val -> {

                    if (!isAdded() || getView() == null) return;   // جلوگیری از کرش وقتی ویو نابود شده
                    rightSlider.setEnabled(true);
                    fadeIn(rightSlider);
                    fadeIn(rightSliderText);

                    Log.d(TAG, "right val " + val);
                    rightSlider.setProgress(val);
                    rightSliderText.setText(String.valueOf(val));
                    Log.d(TAG, "right value: **");

                }, androidx.core.content.ContextCompat.getMainExecutor(requireContext()))
                .exceptionally(e -> {

                    Log.v(TAG, "right error " + e);

                    rightSlider.setEnabled(false);
                    fadeOut(rightSlider);
                    fadeOut(rightSliderText);
                    rightSlider.setProgress(1);
                    rightSliderText.setText("" + 1+"");
                    return null;
                });

        rightSlider.setOnRangeChangedListener(new OnRangeChangedListener() {
            @Override
            public void onRangeChanged(RangeSeekBar view, float leftValue, float rightValue, boolean isFromUser) {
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
                setRightVolumeInGlobal(value);
                DeviceManager.getInstance().changeVolumeRight(value);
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