package com.pec.cubes;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;

import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textview.MaterialTextView;
import com.pec.cubes.HA.DeviceManager;
import com.pec.cubes.devices.SharedViewModel;

import java.util.List;
import java.util.concurrent.CompletableFuture;


public class EnvironmentFragment extends Fragment {

    final private String TAG = EnvironmentFragment.class.getName();

    MaterialButton universalBtn,  restaurantBtn,   musicBtn,
     quietBtn,     noisyBtn,     speachBtn,     windyBtn;

    MaterialTextView universalText,     restaurantText,     musicText,
    quietText,     noisyText,
     speachText,     windyText;

    MaterialButton[] buttons;
    MaterialTextView[] titles;

    private int leftMemory = -1, rightMemory = -1;


    void doAction(boolean b) {
        Fragment parentFragment = getParentFragment();

        if(parentFragment instanceof HomeFragment) {
            ((HomeFragment) parentFragment).visibleMenuEnvironment(b);
        }
    }

    void changeEnvironment(int numberEnvironment) {
        Fragment parentFragment = getParentFragment();

        ((GlobalClass) this.getActivity().getApplication()).setNumberEnvironment(numberEnvironment);

        if(parentFragment instanceof HomeFragment) {
            ((HomeFragment) parentFragment).setEnvironment(numberEnvironment);
        }
    }

    void getEnvironment() {
        Fragment parentFragment = getParentFragment();

        int e = ((GlobalClass) this.getActivity().getApplication()).getNumberEnvironment();

        checkEnv(e);

        if(parentFragment instanceof HomeFragment) {
            ((HomeFragment) parentFragment).setEnvironment(e);
        }
    }


    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_environment, container, false);
        MaterialButton close_btn = view.findViewById(R.id.closeBtn);

        universalBtn = view.findViewById(R.id.universalBtn);
        universalText = view.findViewById(R.id.universalText);
        restaurantBtn = view.findViewById(R.id.restaurantBtn);
        restaurantText = view.findViewById(R.id.restaurantText);
        musicBtn = view.findViewById(R.id.musicBtn);
        musicText = view.findViewById(R.id.musicText);
        quietBtn = view.findViewById(R.id.quietBtn);
        quietText = view.findViewById(R.id.quietText);
        noisyBtn = view.findViewById(R.id.noisyBtn);
        noisyText = view.findViewById(R.id.noisyText);
        speachBtn = view.findViewById(R.id.speachBtn);
        speachText = view.findViewById(R.id.speachText);
        windyBtn = view.findViewById(R.id.windyBtn);
        windyText = view.findViewById(R.id.windyText);

        MaterialButton[] _buttons = {universalBtn, restaurantBtn, musicBtn,
                quietBtn,     noisyBtn,     speachBtn,     windyBtn};
        MaterialTextView[] _titles = {universalText,     restaurantText,     musicText,
                quietText,     noisyText,speachText,     windyText};
        buttons = _buttons;
        titles = _titles;

        close_btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                doAction(false);
            }
        });

        SharedViewModel vm = new ViewModelProvider(requireActivity()).get(SharedViewModel.class);
        vm.bindToDevices(DeviceManager.getInstance());
        vm.getLeftMemory().observe(getViewLifecycleOwner(), c -> {

            Log.d(TAG, "left M: " + c);
            if (c > -1) {
                leftMemory = c;
                changeEnvironment(c);
                ((GlobalClass) this.getActivity().getApplication()).setNumberEnvironment(c);
                if (rightMemory != leftMemory)
                    vm.setRightMemory(c);

                getEnvironment();
            }

        });

        vm.getRightMemory().observe(getViewLifecycleOwner(), c -> {
            Log.d(TAG, "right M: " + c);
            if (c > -1)
            {
                rightMemory = c;
                ((GlobalClass) this.getActivity().getApplication()).setNumberEnvironment(c);
                changeEnvironment(c);

                if (leftMemory > -1 && leftMemory != rightMemory)
                {
                    vm.setRightMemory(leftMemory);
                    ((GlobalClass) this.getActivity().getApplication()).setNumberEnvironment(leftMemory);
                    changeEnvironment(leftMemory);
                }

                getEnvironment();
            }

        });

        /*for (MaterialButton btn : buttons)
        {
            click(btn, java.util.Arrays.asList(buttons).indexOf(btn));
        }*/
        // Set explicit environment codes for each button
        click(quietBtn, 1);      // quiet -> 1
        click(noisyBtn, 2);      // noisy -> 2
        click(speachBtn, 3);     // speech -> 3
        click(restaurantBtn, 4); // restaurant -> 4
        click(musicBtn, 5);      // music -> 5
        click(windyBtn, 6);      // windy -> 6
        click(universalBtn, 8);  // universal -> 8


        view.post(() -> {
            for (MaterialButton btn : buttons)
            {
                int sizeButton = view.getHeight() * 2 / 10;
                setDimensions(btn, sizeButton, sizeButton);

                btn.setIconSize(sizeButton - sizeButton/3);
            }
        });

        /*envI.thenAcceptAsync(val -> {
                    if (!isAdded() || getView() == null) return;   // جلوگیری از کرش وقتی ویو نابود شده
                    activeEnvButton(buttons[val], titles[val]);
                    changeEnvironment(val);
                }, androidx.core.content.ContextCompat.getMainExecutor(requireContext()))
                .exceptionally(e -> {
                    return null;
                });*/

        getEnvironment();

        view.findViewById(R.id.envPage).setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event){
                if(event.getAction() == MotionEvent.ACTION_MOVE)
                    doAction(false);
                return true;
            }
        });

//        view.findViewById(R.id.envPage).setOnTouchListener(
//                new OnSwipeTouchListener(view.getContext()) {
//
//            public void onSwipeTop() {
//                doAction(false);
//            }
//
//        });

        return view;
    }

    private void setDimensions(View view, int width, int height){
        android.view.ViewGroup.LayoutParams params = view.getLayoutParams();
        params.width = width + 5;
        params.height = height-5;
        view.setLayoutParams(params);
    }
    private void click(MaterialButton btn, final int numberEnv) {
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                checkEnv(numberEnv);
                changeEnvironment(numberEnv);
            }
        });
    }

/*
    private void checkEnv(final int numberEnv) {
        for (MaterialButton btn : buttons)
        {
            deactiveEnvButton(btn);
        }

        for (MaterialTextView title : titles)
        {
            deactiveEnvTitle(title);
        }

        activeEnvButton(buttons[numberEnv], titles[numberEnv]);
    }*/
private void checkEnv(final int numberEnv) {
    for (MaterialButton btn : buttons) {
        deactiveEnvButton(btn);
    }
    for (MaterialTextView title : titles) {
        deactiveEnvTitle(title);
    }
    int idx = envToIndex(numberEnv);
    Log.i(TAG, "hi " + numberEnv +", " + idx);

    if (idx >= 0) activeEnvButton(buttons[idx], titles[idx]);
}


    @SuppressLint("RestrictedApi")
    private void deactiveEnvButton(MaterialButton btn) {
//        Drawable background = btn.getBackground();
//        background.setTint(ContextCompat.getColor(getContext(), R.color.darkGrey));
//        btn.setBackgroundDrawable(background);
        btn.setIconTintResource(R.color.lightGrey);

        btn.setSupportBackgroundTintList(ContextCompat.getColorStateList(getContext(), R.color.darkGrey));
    }
    private void deactiveEnvTitle(MaterialTextView title) {
        title.setTextColor(Color.parseColor("#A7A8A9"));
    }

    @SuppressLint("RestrictedApi")
    private void activeEnvButton(MaterialButton btn, MaterialTextView title) {
//        Drawable background = btn.getBackground();
//        background.setTint(ContextCompat.getColor(getContext(), R.color.envColor));
//        btn.setBackgroundDrawable(background);
        btn.setIconTintResource(R.color.white);
        title.setTextColor(Color.WHITE);

        btn.setSupportBackgroundTintList(ContextCompat.getColorStateList(getContext(), R.color.envColor));
    }

    private int envToIndex(int code) {
        switch (code) {
            case 8:  return java.util.Arrays.asList(buttons).indexOf(universalBtn);
            case 4:  return java.util.Arrays.asList(buttons).indexOf(restaurantBtn);
            case 5:  return java.util.Arrays.asList(buttons).indexOf(musicBtn);
            case 1:  return java.util.Arrays.asList(buttons).indexOf(quietBtn);
            case 2:  return java.util.Arrays.asList(buttons).indexOf(noisyBtn);
            case 3:  return java.util.Arrays.asList(buttons).indexOf(speachBtn);
            case 6:  return java.util.Arrays.asList(buttons).indexOf(windyBtn);
            default: return -1;
        }
    }

}