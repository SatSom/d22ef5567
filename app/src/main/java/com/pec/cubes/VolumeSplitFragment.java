package com.pec.cubes;


import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import android.os.Vibrator;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.SeekBar;
import android.widget.Toast;

import com.google.android.material.slider.Slider;
import com.google.android.material.textview.MaterialTextView;
import com.pec.cubes.HA.DeviceManager;
import com.pec.cubes.Utils.VerticalIntSlider;
import com.pec.cubes.devices.SharedViewModel;

import java.util.concurrent.CompletableFuture;


public class VolumeSplitFragment extends Fragment {

    private final String TAG = this.getClass().getName();

    private int leftValueV = -11, rightValueV = -11;

    private boolean leftAvailable = false, rightAvailable = false;

    private View rootView; // کش کردن ویو



    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        if (rootView == null) {
            rootView = inflater.inflate(R.layout.fragment_volume_split, container, false);
            VerticalIntSlider leftSlider = rootView.findViewById(R.id.leftSlider);
            VerticalIntSlider rightSlider = rootView.findViewById(R.id.rightSlider);
            MaterialTextView leftSliderText = rootView.findViewById(R.id.leftSliderText);
            MaterialTextView rightSliderText = rootView.findViewById(R.id.rightSliderText);

            leftSlider.setValue(getLeftVolumeInGlobal());
            leftSliderText.setText(String.valueOf(getLeftVolumeInGlobal()));
            rightSlider.setValue(getRightVolumeInGlobal());
            rightSliderText.setText(String.valueOf(getRightVolumeInGlobal()));

            SharedViewModel vm = new ViewModelProvider(requireActivity()).get(SharedViewModel.class);
            vm.bindToDevices(DeviceManager.getInstance());

            vm.getLeftVolume().observe(getViewLifecycleOwner(), v -> {
                boolean ok = v != null && v >= 0;
                leftSlider.setEnabled(ok);
                leftSliderText.setText(ok ? String.valueOf(v) : "");
                if (ok && leftSlider.getValue() != v)
                {
                    if (!v.equals(getLeftVolumeInGlobal())) toast(".:Left Synced:.");
                    setLeftVolumeInGlobal(v);
                    leftSlider.setValue(v); // جلوگیری از لوپ
                }
            });

            vm.getRightVolume().observe(getViewLifecycleOwner(), v -> {
                boolean ok = v != null && v >= 0;
                rightSlider.setEnabled(ok);
                rightSliderText.setText(ok ? String.valueOf(v) : "");
                if (ok && rightSlider.getValue() != v) {
                    if (!v.equals(getRightVolumeInGlobal())) toast(".:Right Synced:.");
                    setRightVolumeInGlobal(v);
                    rightSlider.setValue(v); // جلوگیری از لوپ
                }
            });

            vm.isLeftConnected().observe(getViewLifecycleOwner(), c -> {
                leftAvailable = c;
                if (Boolean.TRUE.equals(c)) {
                    fadeIn(leftSlider);
                } else {
                    fadeOut(leftSlider);
                }
            });

            vm.isRightConnected().observe(getViewLifecycleOwner(), c -> {
                rightAvailable = c;
                if (Boolean.TRUE.equals(c)) {
                    fadeIn(rightSlider);
                } else {
                    fadeOut(rightSlider);
                }
            });


            leftSlider.setOnValueChangeListener(new VerticalIntSlider.OnValueChangeListener() {
                @Override
                public void onStartTrackingTouch(VerticalIntSlider view) {  }

                @Override
                public void onValueChanging(VerticalIntSlider view, int value, boolean fromUser) {
                    if (!fromUser) return;
                    leftSliderText.setText(String.valueOf(value));
                }

                @Override public void onValueChangeFinished(VerticalIntSlider v, int value) {
                    Vibrator vib = requireContext().getSystemService(Vibrator.class);
                    if (vib!=null) vib.vibrate(75);
                    vm.setLeftVolume(value); // Optimistic UI را خود اسلایدر نشان می‌دهد؛

                    setLeftVolumeInGlobal(value);
                }
            });

            rightSlider.setOnValueChangeListener(new VerticalIntSlider.OnValueChangeListener() {
                @Override
                public void onStartTrackingTouch(VerticalIntSlider view) { }

                @Override
                public void onValueChanging(VerticalIntSlider view, int value, boolean fromUser) {
                    if (!fromUser) return;
                    rightSliderText.setText(String.valueOf(value));
                }

                @Override
                public void onValueChangeFinished(VerticalIntSlider view, int value) {
                    Vibrator vibrator = getContext().getSystemService(Vibrator.class);
                    vibrator.vibrate(75);
                    vm.setRightVolume(value); // Optimistic UI را خود اسلایدر نشان می‌دهد؛
                    setRightVolumeInGlobal(value);
                }
            });
        }


        return rootView;
    }


    private void fadeIn(View view) {
        view.setEnabled(true);
        view.animate()
                .alpha(1f)
                .setDuration(250)
                .start();
    }

    private void fadeOut(View view) {
        view.setEnabled(false);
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

    private int getLeftVolumeInGlobal()
    {
        return ((GlobalClass) this.getActivity().getApplication()).getLeftVolume();
    }
    private int getRightVolumeInGlobal()
    {
        return ((GlobalClass) this.getActivity().getApplication()).getRightVolume();
    }

    private void toast(String msg) {
        Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
    }
}