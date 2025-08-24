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
    private int leftValueV = -11, rightValueV = -11, defaultValue, diffValue;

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

        // Default UI
        int uiDValue = Math.max( ((GlobalClass) this.getActivity().getApplication()).getLeftVolume(),
                ((GlobalClass) this.getActivity().getApplication()).getRightVolume());
        volumeSlider.setProgress(uiDValue);
        sliderValueText.setText(String.valueOf(uiDValue));

// ترکیب دو مقدار و انتخاب ماکس غیر-null
        leftSafe.thenCombine(rightSafe, (l, r) -> {
                    if (l == null && r == null) return null;
                    if (l == null) {
                        ((GlobalClass) this.getActivity().getApplication()).setRightVolume(r);
                        rightValueV = r;
                        return r;
                    }
                    if (r == null) {
                        ((GlobalClass) this.getActivity().getApplication()).setLeftVolume(l);
                        leftValueV = l;
                        return l;
                    }

                    ((GlobalClass) this.getActivity().getApplication()).setRightVolume(r);
                    rightValueV = r;

                    ((GlobalClass) this.getActivity().getApplication()).setLeftVolume(l);
                    leftValueV = l;

                    Log.v(TAG, "@- set l: " + leftValueV + ", set R: " + rightValueV);
//                    Log.w(TAG, "left " + l + ", right: " + r);
                    return Math.max(l, r);
                })
                .thenAcceptAsync(maxValue -> {
                    // اجرای روی main thread
                    if (maxValue != null) {
                        fadeIn(volumeSlider);
                        int uiValue = maxValue;

                        volumeSlider.setProgress(uiValue);
                        sliderValueText.setText(String.valueOf(uiValue));
                        volumeSlider.setEnabled(true);
                    } else {
                        // هر دو fail شدن
                        volumeSlider.setEnabled(false);
                        fadeOut(volumeSlider);
                        sliderValueText.setText("—"); // یا هر fallback دلخواه
                    }
                }, androidx.core.content.ContextCompat.getMainExecutor(requireContext()));

        volumeSlider.setOnRangeChangedListener(new OnRangeChangedListener() {
            @Override
            public void onRangeChanged(RangeSeekBar view, float leftValue, float rightValue, boolean isFromUser) {
                sliderValueText.setText(""+(int) leftValue);

//                Log.v(TAG, "# - set l: " + leftValueV + ", set R: " + rightValueV);
                if (leftValueV != rightValueV)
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

                Log.v(TAG, "*- set l: " + leftValueV + ", set R: " + rightValueV);

            }

            @Override
            public void onStartTrackingTouch(RangeSeekBar view, boolean isLeft) {

                diffValue = (int) view.getLeftSeekBar().getProgress();
//                Log.v(TAG, "diff value: " + diffValue);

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
//                int value = (int) view.getLeftSeekBar().getProgress();

                Log.v(TAG, "finished -> set l: " + leftValueV + ", set R: " + rightValueV);
                DeviceManager.getInstance().changeVolumeLeft(leftValueV);
                DeviceManager.getInstance().changeVolumeRight(rightValueV);

                setLeftVolumeInGlobal(leftValueV);
                setRightVolumeInGlobal(rightValueV);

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


    private void setLeftVolumeInGlobal(int value)
    {
        ((GlobalClass) this.getActivity().getApplication()).setLeftVolume(value);
    }
    private void setRightVolumeInGlobal(int value)
    {
        ((GlobalClass) this.getActivity().getApplication()).setRightVolume(value);
    }

}