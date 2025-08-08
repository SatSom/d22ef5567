package com.pec.cubes;

import android.os.Bundle;

import androidx.fragment.app.Fragment;

import android.os.Vibrator;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.google.android.material.textview.MaterialTextView;
import com.jaygoo.widget.OnRangeChangedListener;
import com.jaygoo.widget.RangeSeekBar;
import com.jaygoo.widget.VerticalRangeSeekBar;
import com.pec.cubes.HA.DeviceManager;

import java.util.concurrent.CompletableFuture;


public class MuteFragment extends Fragment {

    private final String TAG = this.getClass().getName();

    private MaterialTextView volumeTextLeft, volumeTextRight;
    private int leftValueV = -10, rightValueV = -10, defaultValue, diffValue;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.fragment_mute, container, false);
        VerticalRangeSeekBar volumeSlider = rootView.findViewById(R.id.slider);
        MaterialTextView sliderValueText = rootView.findViewById(R.id.volumeText);
        volumeTextLeft = rootView.findViewById(R.id.volumeTextLeft);
        volumeTextRight = rootView.findViewById(R.id.volumeTextRight);

        CompletableFuture<Integer> volumeRightValue = DeviceManager.getInstance().getVolumeRight();
        CompletableFuture<Integer> volumeLeftValue = DeviceManager.getInstance().getVolumeLeft();

        // نسخه امن: در صورت Exception -> null
        CompletableFuture<Integer> rightSafe = volumeRightValue.exceptionally(e -> {
            Log.w(TAG, "right failed", e);
            return null;
        });
        CompletableFuture<Integer> leftSafe = volumeLeftValue.exceptionally(e -> {
            Log.w(TAG, "left failed", e);
            return null;
        });

// ترکیب دو مقدار و انتخاب ماکس غیر-null
        leftSafe.thenCombine(rightSafe, (l, r) -> {
                    if (l == null && r == null) return null;
                    if (l == null) return r;
                    if (r == null) return l;
                    return Math.max(l, r);
                })
                .thenAcceptAsync(maxValue -> {
                    // اجرای روی main thread
                    if (maxValue != null) {
                        int uiValue = maxValue / 10; // اگه اسکیل 10x داری
                        volumeSlider.setProgress(uiValue);
                        sliderValueText.setText(String.valueOf(uiValue));
                        volumeSlider.setEnabled(true);
                    } else {
                        // هر دو fail شدن
                        volumeSlider.setEnabled(false);
                        sliderValueText.setText("—"); // یا هر fallback دلخواه
                    }
                }, androidx.core.content.ContextCompat.getMainExecutor(requireContext()));

        volumeSlider.setOnRangeChangedListener(new OnRangeChangedListener() {
            @Override
            public void onRangeChanged(RangeSeekBar view, float leftValue, float rightValue, boolean isFromUser) {
                sliderValueText.setText(""+(int) leftValue);

                if (diffValue != (int)leftValue)
                {
                    if (diffValue > (int) leftValue)
                    {
                        leftValueV--;
                        rightValueV--;
                    }
                    else {
                        leftValueV++;
                        rightValueV++;
                    }

                    leftValueV = Math.min(Math.max(leftValueV, 1) , 10);
                    rightValueV = Math.min(Math.max(rightValueV, 1) , 10);

                    volumeTextLeft.setText(""+ leftValueV);
                    volumeTextRight.setText(""+ rightValueV);
                    diffValue = (int)leftValue;
                }
            }

            @Override
            public void onStartTrackingTouch(RangeSeekBar view, boolean isLeft) {

                diffValue = (int) view.getLeftSeekBar().getProgress();

                if (leftValueV != rightValueV)
                {
                    fadeIn(volumeTextLeft);
                    fadeIn(volumeTextRight);
                }


            }

            @Override
            public void onStopTrackingTouch(RangeSeekBar view, boolean isLeft) {

                Vibrator vibrator = getContext().getSystemService(Vibrator.class);
                vibrator.vibrate(75);
                int value = (int) view.getLeftSeekBar().getProgress() *10;
                DeviceManager.getInstance().changeVolumeLeft(leftValueV);
                DeviceManager.getInstance().changeVolumeRight(rightValueV);

                fadeOut(volumeTextLeft);
                fadeOut(volumeTextRight);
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
                .alpha(0f)
                .setDuration(250)
                .start();
    }



}