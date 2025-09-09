package com.pec.cubes;


import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;

import androidx.annotation.*;
import androidx.fragment.app.*;

import android.os.Handler;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.ScaleAnimation;
import android.view.animation.TranslateAnimation;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.textview.MaterialTextView;
import com.pec.cubes.HA.ConnectionManager;
import com.pec.cubes.HA.DeviceManager;
import com.pec.cubes.devices.HA_ItemModel;
import com.pec.cubes.devices.SharedViewModel;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.transition.*;

import java.util.concurrent.CompletableFuture;

import iam.thevoid.batteryview.BatteryView;


public class HomeFragment extends Fragment {

    private final String TAG = this.getClass().getName();
    BottomNavigationView bottomNavigationView;
    FrameLayout childFragmentContainer;

    MaterialTextView environmentTitle;
    ShapeableImageView environmentImage;
//    GlobalClass globals;

    boolean environmentIsOpen = false;

    LinearLayout leftBatteryLayout, rightBatteryLayout;
    BatteryView leftBatteryView, rightBatteryView;
    TextView leftBatteryTV, rightBatteryTV;

    MaterialButton env_btn;
    private int navigationStore = 0;
    private int childHeight, navigationWidth, navigationHeight;
    private float navigationY;
    MuteFragment muteFragment = new MuteFragment();
    MicDirectionFragment micDirectionFragment = new MicDirectionFragment();

    private int durationAnimation = 400;

    View rootViewHome;
    FrameLayout envLayout;

    private SharedViewModel vm;
    private Handler handler = new Handler();
    private Runnable connectionCheck;
    private int itemId;



    public void visibleMenuEnvironment(boolean b) {
        if(b) {

//            env_btn.setEnabled(false);
//            toggleAlpha(env_btn.getIcon(), false);
            bottomNavigationView.getMenu().setGroupEnabled(0, false);
            /*ValueAnimator widthAnimator = ValueAnimator.ofInt(bottomNavigationView.getWidth(),
                    bottomNavigationView.getWidth() * 9/10);
            widthAnimator.setDuration(durationAnimation);
            widthAnimator.setInterpolator(new DecelerateInterpolator());
            widthAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator animation) {
                    bottomNavigationView.getLayoutParams().width = (int) animation.getAnimatedValue();
                    bottomNavigationView.requestLayout();
                }
            });
            widthAnimator.start();*/

//            childFragmentContainer.setScaleX(0.9f);
//            bottomNavigationView.setScaleX(0.9f);
            scaleView(childFragmentContainer, 1f, 0.9f, 1, 1);
            scaleView(bottomNavigationView, 1f, 0.9f, 1, 1);

            ValueAnimator heightAnimator = ValueAnimator.ofInt(bottomNavigationView.getHeight(),
                    bottomNavigationView.getHeight() + 150);
            heightAnimator.setDuration(durationAnimation);
            heightAnimator.setInterpolator(new DecelerateInterpolator());
            heightAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator animation) {
                    bottomNavigationView.getLayoutParams().height = (int) animation.getAnimatedValue();
                    bottomNavigationView.requestLayout();
                }
            });
            heightAnimator.start();

            toggleAnimation(bottomNavigationView, false);

            addEnvFragment();
            if(navigationStore == 3)
                micDirectionFragment.OpenEnv(!environmentIsOpen);
            environmentIsOpen = true;
        } else {
            if(navigationStore == 3)
                micDirectionFragment.OpenEnv(!environmentIsOpen);
            environmentIsOpen = false;
            /*int parentWidth = ((View)bottomNavigationView.getParent()).getMeasuredWidth();
            ValueAnimator widthAnimator = ValueAnimator.ofInt(bottomNavigationView.getWidth(),
                    parentWidth);
            widthAnimator.setDuration(durationAnimation);
            widthAnimator.setInterpolator(new DecelerateInterpolator());
            widthAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator animation) {
                    bottomNavigationView.getLayoutParams().width = (int) animation.getAnimatedValue();
                    bottomNavigationView.requestLayout();
                }
            });
            widthAnimator.start();*/
//            childFragmentContainer.setScaleX(1f);
//            bottomNavigationView.setScaleX(1f);
            scaleView(childFragmentContainer, 0.9f, 1f, 1, 1);
            scaleView(bottomNavigationView, 0.9f, 1f, 1, 1);

            ValueAnimator heightAnimator = ValueAnimator.ofInt(bottomNavigationView.getHeight(),
                    bottomNavigationView.getHeight() - 150);
            heightAnimator.setDuration(durationAnimation);
            heightAnimator.setInterpolator(new DecelerateInterpolator());
            heightAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator animation) {
                    bottomNavigationView.getLayoutParams().height = (int) animation.getAnimatedValue();
                    bottomNavigationView.requestLayout();
                }
            });
            heightAnimator.start();

            toggleAnimation(bottomNavigationView, true);
            removeEnvFragment();
            bottomNavigationView.getMenu().setGroupEnabled(0, true);
            env_btn.setEnabled(true);
//            toggleAlpha(env_btn.getIcon(), true);
        }
    }

    public void setEnvironment(int numberEnvironment) {
        switch (numberEnvironment) {
            case 8:
                environmentTitle.setText("Universal");
                environmentImage.setImageResource(R.drawable.universal);
                break;
            case 4:
                environmentTitle.setText("Restaurant");
                environmentImage.setImageResource(R.drawable.restaurant);
                break;
            case 5:
                environmentTitle.setText("Music");
                environmentImage.setImageResource(R.drawable.music);
                break;
            case 1:
                environmentTitle.setText("Quiet");
                environmentImage.setImageResource(R.drawable.quiet);
                break;
            case 2:
                environmentTitle.setText("Noisy");
                environmentImage.setImageResource(R.drawable.noisy);
                break;
            case 3:
                environmentTitle.setText("Speech");
                environmentImage.setImageResource(R.drawable.speech);
                break;
            case 6:
                environmentTitle.setText("Windy");
                environmentImage.setImageResource(R.drawable.windy);
                break;
        }
        vm.setLeftMemory(numberEnvironment);
        vm.setRightMemory(numberEnvironment);

        ((GlobalClass) this.getActivity().getApplication()).setNumberEnvironment(numberEnvironment);
    }


    private boolean leftAvailable = false, rightAvailable = false, init = false;


    private int leftMemory = -1, rightMemory = -1;
    @Override
    public void onDestroyView() {
        super.onDestroyView();
//        handler.removeCallbacks(connectionCheck); // جلوگیری از memory leak
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
            // گرفتن ID از bundle
        itemId = getArguments().getInt("itemId");

        vm = new ViewModelProvider(requireActivity()).get(SharedViewModel.class);
        vm.bindToDevices(DeviceManager.getInstance());

        leftBatteryLayout = requireActivity().findViewById(R.id.batteryLeftLayout);
        leftBatteryView =   requireActivity().findViewById(R.id.leftBatteryMain);
        leftBatteryTV = requireActivity().findViewById(R.id.leftBattery_tvMain);
        rightBatteryLayout = requireActivity().findViewById(R.id.batteryRightLayout);
        rightBatteryView =   requireActivity().findViewById(R.id.rightBatteryMain);
        rightBatteryTV = requireActivity().findViewById(R.id.rightBattery_tvMain);

        vm.getLeftBattery().observe(getViewLifecycleOwner(), level ->{
            if (level > 0)
            {
                leftBatteryLayout.setAlpha(1);
                int safeLevel = (level != null) ? (int) Math.round(level) : 0;
                leftBatteryView.setBatteryLevel(safeLevel);
                leftBatteryTV.setText(safeLevel + "%");
            }
            else
                leftBatteryLayout.setAlpha(0);
        });

        vm.getRightBattery().observe(getViewLifecycleOwner(), level ->{
            if (level > 0)
            {
                rightBatteryLayout.setAlpha(1);
                int safeLevel = (level != null) ? (int) Math.round(level) : 0;
                rightBatteryView.setBatteryLevel(safeLevel);
                rightBatteryTV.setText(safeLevel + "%");
            }
            else
                rightBatteryLayout.setAlpha(0);
        });

        init = false;
            // شروع بررسی اتصال

        vm.isLeftConnected().observe(getViewLifecycleOwner(), c -> {
            leftAvailable = c;
//            Toast.makeText(this.getContext(), "L: " + c, Toast.LENGTH_SHORT).show();

            if (Boolean.FALSE.equals(c) && !rightAvailable && init) {
                requireActivity().runOnUiThread(() -> {
                Toast.makeText(this.getContext(), "Disconnected or Low Battery", Toast.LENGTH_SHORT).show();
                    NavHostFragment.findNavController(HomeFragment.this).popBackStack();
                });
            }

        });
        vm.isRightConnected().observe(getViewLifecycleOwner(), c -> {
            rightAvailable = c;
//            Toast.makeText(this.getContext(), "R: " + c, Toast.LENGTH_SHORT).show();

//            if (Boolean.FALSE.equals(c) && !leftAvailable)
//                Toast.makeText(this.getContext(), "wow R", Toast.LENGTH_SHORT).show();
            init = true;
        });

        vm.getLeftMemory().observe(getViewLifecycleOwner(), c -> {

            Log.d(TAG, "left M: " + c);
            if (c > -1) {
                leftMemory = c;
                setEnvironment(c);
                ((GlobalClass) this.getActivity().getApplication()).setNumberEnvironment(c);
                if (rightMemory != leftMemory)
                    vm.setRightMemory(c);
            }
            else {
                setEnvironment(1);
            }


        });

        vm.getRightMemory().observe(getViewLifecycleOwner(), c -> {
            Log.d(TAG, "right M: " + c);
            if (c > -1)
            {
                rightMemory = c;
                ((GlobalClass) this.getActivity().getApplication()).setNumberEnvironment(c);
                setEnvironment(c);

                if (leftMemory > -1 && leftMemory != rightMemory)
                {
                    vm.setRightMemory(leftMemory);
                    ((GlobalClass) this.getActivity().getApplication()).setNumberEnvironment(leftMemory);
                    setEnvironment(leftMemory);
                }
            }
            else {
                setEnvironment(1);
            }

        });

        /*
        connectionCheck = () -> {
            HA_ItemModel currentItem = DeviceManager.getInstance().getItems().get(itemId);

//            Log.v(TAG, "itemID : " + itemId + "و " + currentItem.isConnected() + ", " + );

            requireActivity().runOnUiThread(() -> {
//                    NavHostFragment.findNavController(HomeFragment.this).popBackStack();
                Toast.makeText(this.getContext(), currentItem.getLeftDevice().getVolume()+ ", r: " +
                        currentItem.getRightDevice().connectionStatus, Toast.LENGTH_SHORT).show();
            });

            if (currentItem == null || !currentItem.isConnected() || !ConnectionManager.getInstance().getDevicesConnection()) {
                Log.w(TAG, "Connection lost. Exiting...");

//                requireActivity().runOnUiThread(() -> {
////                    NavHostFragment.findNavController(HomeFragment.this).popBackStack();
//                    Toast.makeText(this.getContext(), currentItem.getLeftDevice().getBatteryLevel()+ ", r: " +
//                            currentItem.getRightDevice().getBatteryLevel(), Toast.LENGTH_SHORT).show();
//                });
                handler.postDelayed(connectionCheck, 1000);
            } else {
                handler.postDelayed(connectionCheck, 1000); // چک دوباره بعد ۱ ثانیه
            }
        };

        handler.postDelayed(connectionCheck, 1000);
*/

        View rootViewHome = inflater.inflate(R.layout.fragment_home, container, false);
        env_btn = rootViewHome.findViewById(R.id.environmentBtn);
        MaterialButton return_btn = rootViewHome.findViewById(R.id.returnBtn);
        bottomNavigationView = rootViewHome.findViewById(R.id.bottomNavigationHomeView);
        childFragmentContainer = rootViewHome.findViewById(R.id.child_fragment_container);

        environmentTitle = rootViewHome.findViewById(R.id.environmentTitle);
        environmentImage = rootViewHome.findViewById(R.id.environmentImage);

        envLayout = rootViewHome.findViewById(R.id.env_fragment_container);

        env_btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                visibleMenuEnvironment(!environmentIsOpen);
            }
        });

//        return_btn.setOnClickListener(new View.OnClickListener() {
//            @Override
//            public void onClick(View v) {
//                visibleMenuEnvironment(false);
//            }
//        });

        replaceFragment(new MuteFragment());

        bottomNavigationView.setOnItemSelectedListener(item -> {

            switch (item.getItemId()){
                case R.id.muteScreen:
                    navigationStore = 0;
//                    replaceFragment(muteFragment);
                    replaceFragment(new MuteFragment());
                    break;
                case R.id.volumeSplitScreen:
                    navigationStore = 1;
                    replaceFragment(new VolumeSplitFragment());
                    break;
                /*case R.id.equlizerScreen:
                    navigationStore = 2;
                    replaceFragment(new EqulizerFragment());
                    break;
                case R.id.micScreen:
                    navigationStore = 3;
                    replaceFragment(micDirectionFragment);
                    break;*/
            }

            return true;
        });

        /*
        rootViewHome.post(() -> {
            DeviceManager.getInstance().changeMemories(0);
            DeviceManager.getInstance().changeVolumes(6);
        });*/

        return rootViewHome;
    }



    private void replaceFragment(Fragment fragment){
        FragmentManager fragmentManager = getChildFragmentManager();
        FragmentTransaction fragmentTransaction = fragmentManager.beginTransaction();

        fragmentTransaction.replace(R.id.child_fragment_container, fragment);
        fragmentTransaction.commit();
    }

    private void addEnvFragment() {
        FragmentManager fragmentManager = getChildFragmentManager();
        FragmentTransaction fragmentTransaction = fragmentManager.beginTransaction();

        fragmentTransaction.setCustomAnimations(R.anim.slide_in_up, 0,
                R.anim.slide_out_up, 0);

        fragmentTransaction.replace(R.id.env_fragment_container, new EnvironmentFragment());
        fragmentTransaction.commit();

//        getChildFragmentManager()
//                .beginTransaction()
//                .setCustomAnimations( R.animator.slide_up, 0, 0, R.animator.slide_down)
//                .show( new EnvironmentFragment())
//                .commit();

//        FragmentManager fragmentManager = getChildFragmentManager();
//
//        FragmentTransaction transaction = fragmentManager.beginTransaction();
//        transaction.setCustomAnimations(R.anim.enter, R.anim.exit, R.anim.pop_enter, R.anim.pop_exit);
//
////        CustomFragment newCustomFragment = CustomFragment.newInstance();
//        transaction.replace(R.id.env_fragment_container, new EnvironmentFragment());
//        transaction.addToBackStack(null);
//        transaction.commit();
    }

    private void removeEnvFragment() {
        FragmentManager fragmentManager = getChildFragmentManager();
        Fragment fragment = fragmentManager.findFragmentById(R.id.env_fragment_container);
        FragmentTransaction fragmentTransaction = fragmentManager.beginTransaction();

        fragmentTransaction.setCustomAnimations(0, R.anim.slide_out_up,
                0, R.anim.slide_in_up);

        if (fragment != null)
            fragmentTransaction.remove(fragment).commit();
    }


    public void scaleView(View v, float startScaleX, float endScaleX, float startScaleY, float endScaleY) {
        Animation anim = new ScaleAnimation(
                startScaleX, endScaleX, // Start and end values for the X axis scaling
                startScaleY, endScaleY, // Start and end values for the Y axis scaling
                Animation.RELATIVE_TO_SELF, 0.5f, // Pivot point of X scaling
                Animation.RELATIVE_TO_SELF, 1.25f); // Pivot point of Y scaling
        anim.setFillAfter(true); // Needed to keep the result of the animation
        anim.setDuration(500);
        v.startAnimation(anim);
    }

    private void toggleAnimation(View view, boolean show) {
        if(show) {
            view.animate()
                    .translationY(0)
                    .setDuration(durationAnimation);
//                    .setListener(new AnimatorListenerAdapter() {
//                        @Override
//                        public void onAnimationEnd(Animator animation) {
//                            super.onAnimationEnd(animation);
//                            bottomNavigationView.getMenu().setGroupVisible(0, false);
//                        }
//                    });
        }  else {
            float between = view.getY() + view.getHeight() - (envLayout.getY() + envLayout.getHeight());

            view.animate()
                    .translationY( -between/2.25f)
                    .setDuration(durationAnimation);
//                    .setListener(new AnimatorListenerAdapter() {
//                        @Override
//                        public void onAnimationEnd(Animator animation) {
//                            super.onAnimationEnd(animation);
//                            bottomNavigationView.getMenu().setGroupVisible(0, true);
//                        }
//                    });
        }
    }

    private void toggleAlpha(Drawable drawable, boolean show) {
        if(show) {
            ObjectAnimator animator = ObjectAnimator.ofPropertyValuesHolder(drawable,
                    PropertyValuesHolder.ofInt("alpha", 0, 100));
            animator.setTarget(drawable);
            animator.setDuration(durationAnimation);
            animator.start();
        }  else {
            ObjectAnimator animator = ObjectAnimator.ofPropertyValuesHolder(drawable,
                    PropertyValuesHolder.ofInt("alpha", 0, 100));
            animator.setTarget(drawable);
            animator.setDuration(durationAnimation);
            animator.start();
        }
    }
}