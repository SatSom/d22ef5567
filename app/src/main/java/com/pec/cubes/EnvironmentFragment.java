package com.pec.cubes;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;

import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textview.MaterialTextView;
import com.pec.cubes.HA.DeviceManager;

import java.util.List;
import java.util.concurrent.CompletableFuture;


public class EnvironmentFragment extends Fragment {

    MaterialButton universalBtn,  restaurantBtn,   musicBtn,
     quietBtn,     noisyBtn,     speachBtn,     windyBtn;

    MaterialTextView universalText,     restaurantText,     musicText,
    quietText,     noisyText,
     speachText,     windyText;

    MaterialButton[] buttons;
    MaterialTextView[] titles;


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

        for (MaterialButton btn : buttons)
        {
            click(btn, java.util.Arrays.asList(buttons).indexOf(btn));
        }

        view.post(() -> {
            for (MaterialButton btn : buttons)
            {
                int sizeButton = view.getHeight() * 2 / 10;
                setDimensions(btn, sizeButton, sizeButton);

                btn.setIconSize(sizeButton - sizeButton/3);
            }
        });

        CompletableFuture<Integer> envI = DeviceManager.getInstance().getMemory();
        envI
                .thenAcceptAsync(val -> {

                    if (!isAdded() || getView() == null) return;   // جلوگیری از کرش وقتی ویو نابود شده
                    activeEnvButton(buttons[val], titles[val]);
                    changeEnvironment(val);

                }, androidx.core.content.ContextCompat.getMainExecutor(requireContext()))
                .exceptionally(e -> {

                    return null;
                });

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
}