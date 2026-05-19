package com.pec.cubes;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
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
    private int leftMemoryEC = -1, rightMemoryEC = -1;

    private int currentMem = -1;
    private boolean firstInit = false;
    SharedViewModel vm;
    Fragment parentFragment;

    private HomeFragment parentHome;

    void doAction(boolean b) {
        if(parentFragment instanceof HomeFragment) {
            ((HomeFragment) parentFragment).visibleMenuEnvironment(b);
        }
    }

    /*
    void changeEnvironment(int numberEnvironment) {
        ((GlobalClass) this.getActivity().getApplication()).setNumberEnvironment(numberEnvironment);

        if(parentFragment instanceof HomeFragment) {
            ((HomeFragment) parentFragment).setEnvironment(numberEnvironment);
        }
    }
/*
    void getEnvironment() {
        int e = ((GlobalClass) this.getActivity().getApplication()).getNumberEnvironment();
        Log.d(TAG, "op");
        checkEnv(e);

        if(parentFragment instanceof HomeFragment) {
            ((HomeFragment) parentFragment).setEnvironment(e);
        }
    }
    */


/*
    void assignVm()
    {
        parentFragment = getParentFragment();
        if(parentFragment instanceof HomeFragment) {
            int m = ((HomeFragment) parentFragment).get_memory();
            checkEnv(m);
        }
    }*/

    public void updateDisplayedProgram(int program) {
        if (program > -1) {
            checkEnv(program);
        }
    }


    private void click4set(MaterialButton btn, int numberEnv) {
        btn.setOnClickListener(v -> {
            if (parentHome != null) {
                parentHome.setCurrentProgram(numberEnv);
                // ARBITRARY just UI
                checkEnv(numberEnv);
            }
        });
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        // if (getParentFragment() instanceof HomeFragment) {
        //     parentHome = (HomeFragment) getParentFragment();

        //     updateDisplayedProgram(parentHome.getCurrentProgram());
        // }

//        vm = ((HomeFragment) parentFragment).getVm();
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

        if (getParentFragment() instanceof HomeFragment) {
            parentHome = (HomeFragment) getParentFragment();

            updateDisplayedProgram(parentHome.getCurrentProgram());
        }

        vm = new ViewModelProvider(requireActivity()).get(SharedViewModel.class);
//        assignVm();
        /*
        vm.bindToDevices(DeviceManager.getInstance());
        vm.getLeftMemory().observe(getViewLifecycleOwner(), c -> {

            Log.d(TAG, "left M: " + c + ", " + getNameMemory(c));
            if (c > -1) {
                leftMemory = c;
                changeEnvironment(c);
                ((GlobalClass) this.getActivity().getApplication()).setNumberEnvironment(c);
                if (rightMemory != leftMemory)
                    vm.setRightMemory(c);

                if(!firstInit) getEnvironment();
                firstInit = true;
            }

        });

        vm.getRightMemory().observe(getViewLifecycleOwner(), c -> {
            Log.d(TAG, "right M: " + c + ", " + getNameMemory(c));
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
                if(!firstInit) getEnvironment();
                firstInit = true;
            }

        });
*/
        //------------------------------------------------------------------------- EC Memory
        vm.getLeftMemoryEC().observe(getViewLifecycleOwner(), c -> {

            Log.d(TAG, "left EC M: " + c + ", " + getNameECMemory(c));
            if (c > -1 && rightMemoryEC < 0) {
                leftMemoryEC = c;
                ((GlobalClass) this.getActivity().getApplication()).setNumberEnvironmentEC(c);

                switch (leftMemoryEC)
                {
                    case 0:
                        activeEnvButtonEC(quietBtn, quietText);
                        break;
                    case 1:
                        activeEnvButtonEC(noisyBtn, noisyText);
                        break;
                    case 2:
                        activeEnvButtonEC(speachBtn, speachText);
                        break;
                    case 3:
                        activeEnvButtonEC(restaurantBtn, restaurantText);
                        break;
                    case 4:
                        activeEnvButtonEC(musicBtn, musicText);
                        break;
                    case 5:
                        activeEnvButtonEC(windyBtn, windyText);
                        break;
                    case 6:
                    case 7:
                    case 8:
                        activeEnvButtonEC(universalBtn, universalText);
                        break;
                }
            }

        });

        vm.getRightMemoryEC().observe(getViewLifecycleOwner(), c -> {
            Log.d(TAG, "right EC M: " + c + ", " + getNameECMemory(c));
            if (c > -1 && leftMemoryEC < 0)
            {
                rightMemoryEC = c;
                ((GlobalClass) this.getActivity().getApplication()).setNumberEnvironmentEC(c);

                switch (rightMemoryEC)
                {
                    case 0:
                        activeEnvButtonEC(quietBtn, quietText);
                        break;
                    case 1:
                        activeEnvButtonEC(noisyBtn, noisyText);
                        break;
                    case 2:
                        activeEnvButtonEC(speachBtn, speachText);
                        break;
                    case 3:
                        activeEnvButtonEC(restaurantBtn, restaurantText);
                        break;
                    case 4:
                        activeEnvButtonEC(musicBtn, musicText);
                        break;
                    case 5:
                        activeEnvButtonEC(windyBtn, windyText);
                        break;
                    case 6:
                    case 7:
                    case 8:
                        activeEnvButtonEC(universalBtn, universalText);
                        break;
                }
            }

        });

        //------------------------------------------------------------------------- EC Memory

        /*for (MaterialButton btn : buttons)
        {
            click(btn, java.util.Arrays.asList(buttons).indexOf(btn));
        }
        // Set explicit environment codes for each button
        click(quietBtn, 1);      // quiet -> 1
        click(noisyBtn, 2);      // noisy -> 2
        click(speachBtn, 3);     // speech -> 3
        click(restaurantBtn, 4); // restaurant -> 4
        click(musicBtn, 5);      // music -> 5
        click(windyBtn, 6);      // windy -> 6
        click(universalBtn, 7);  // universal -> 8
*/
        setupClicks();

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

//        getEnvironment();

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


    private void setupClicks() {
        click4set(quietBtn, 0);
        click4set(restaurantBtn, 3);
        click4set(musicBtn, 4);
        click4set(universalBtn, 6);
        click4set(noisyBtn, 1);
        click4set(speachBtn, 2);
        click4set(windyBtn, 5);
    }

    String getNameMemory(int i)
    {
        switch (i)
        {
            case 0:
                return "quiet";
            case 1:
                return "noisy";
            case 2:
                return "speech";
            case 3:
                return "restaurant";
            case 4:
                return "music";
            case 5:
                return "windy";
            case 6:
                return "universal";
            case 7:
                return "mem7";
            default:
                return "N/A";
        }
    }

        String getNameECMemory(int i)
    {
        switch (i)
        {
            case 0:
                return "quiet";
            case 1:
                return "noisy";
            case 2:
                return "speech";
            case 3:
                return "restaurant";
            case 4:
                return "music";
            case 5:
                return "windy";
            default:
                return "N/A but " + i;
        }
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
                Log.i(TAG, numberEnv + " -------------------> " + getNameMemory(numberEnv));
//                checkEnv(numberEnv);
//                vm.setLeftMemory(numberEnv);
//                vm.setRightMemory(numberEnv);
//                checkEnv(numberEnv);
//                changeEnvironment(numberEnv);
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

public void checkEnv(final int numberEnv) {

    currentMem = numberEnv;
    for (MaterialButton btn : buttons) {
        deactiveEnvButton(btn);
    }
    for (MaterialTextView title : titles) {
        deactiveEnvTitle(title);
    }
    int idx = envToIndex(numberEnv);
    Log.i(TAG, "idx " + numberEnv +", " + idx  + ", " + getNameMemory(numberEnv));

    int num = leftMemoryEC > -1 ? leftMemoryEC : rightMemoryEC;
    setECMemoryOfUI(num);
    if (idx >= 0) activeEnvButton(buttons[idx], titles[idx]);
}


    private void deactiveEnvButton(MaterialButton btn) {
        ColorStateList currentTint = btn.getBackgroundTintList();
        ColorStateList orangeTint = ContextCompat.getColorStateList(btn.getContext(), R.color.orange);

        if (currentTint != null && orangeTint != null && currentTint.equals(orangeTint) && currentMem == 6) {
            return;
        }

        btn.setBackgroundTintList(ContextCompat.getColorStateList(btn.getContext(), R.color.darkGrey));
        btn.setIconTintResource(R.color.lightGrey);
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

    @SuppressLint("RestrictedApi")
    private void activeEnvButtonEC(MaterialButton btn, MaterialTextView title) {
//        Drawable background = btn.getBackground();
//        background.setTint(ContextCompat.getColor(getContext(), R.color.envColor));
//        btn.setBackgroundDrawable(background);
//        btn.setIconTintResource(R.color.white);
        if (currentMem != 146) return;
        if (currentMem != 6) return;

        btn.setIconTintResource(R.color.white);
        title.setTextColor(Color.WHITE);

        btn.setSupportBackgroundTintList(ContextCompat.getColorStateList(getContext(), R.color.orange));
    }

    private int envToIndex(int code) {
        switch (code) {
            case 6:  return java.util.Arrays.asList(buttons).indexOf(universalBtn);
            case 3:  return java.util.Arrays.asList(buttons).indexOf(restaurantBtn);
            case 4:  return java.util.Arrays.asList(buttons).indexOf(musicBtn);
            case 0:  return java.util.Arrays.asList(buttons).indexOf(quietBtn);
            case 1:  return java.util.Arrays.asList(buttons).indexOf(noisyBtn);
            case 2:  return java.util.Arrays.asList(buttons).indexOf(speachBtn);
            case 5:  return java.util.Arrays.asList(buttons).indexOf(windyBtn);
            default: return -1;
        }
    }

    private void setECMemoryOfUI(int num)
    {
        switch (num)
        {
            case 0:
                activeEnvButtonEC(quietBtn, quietText);
                break;
            case 1:
                activeEnvButtonEC(noisyBtn, noisyText);
                break;
            case 2:
                activeEnvButtonEC(speachBtn, speachText);
                break;
            case 3:
                activeEnvButtonEC(restaurantBtn, restaurantText);
                break;
            case 4:
                activeEnvButtonEC(musicBtn, musicText);
                break;
            case 5:
                activeEnvButtonEC(windyBtn, windyText);
                break;
            case 6:
            case 7:
            case 8:
                activeEnvButtonEC(universalBtn, universalText);
                break;
        }
    }
}