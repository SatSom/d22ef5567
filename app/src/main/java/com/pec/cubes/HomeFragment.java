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
import android.os.Looper;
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

import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import iam.thevoid.batteryview.BatteryView;


public class HomeFragment extends Fragment {

    // version 1.2 rel: 2025/9/23
    private final String TAG = this.getClass().getName();
    BottomNavigationView bottomNavigationView;
    FrameLayout childFragmentContainer;

    MaterialTextView environmentTitle;
    ShapeableImageView environmentImage;
//    GlobalClass globals;

    boolean environmentIsOpen = false;

    MaterialButton env_btn;
    private int navigationStore = 0;
    private int childHeight, navigationWidth, navigationHeight;
    private float navigationY;
    MuteFragment muteFragment = new MuteFragment();
    MicDirectionFragment micDirectionFragment = new MicDirectionFragment();

    private int durationAnimation = 400;

    View rootViewHome;
    FrameLayout envLayout;

    private int _memory = -1;
    private SharedViewModel vm;
    private Handler handler = new Handler();
    private Runnable connectionCheck;
    private int itemId;
    private EnvironmentFragment environmentFragment;

    private boolean isTimeoutActiveProgram = false;
    private int currentProgram = -1;
    private Timer currentTimer = null;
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
            default:
                return "N/A => " + i;
        }
    }

    public void setEnvironment(int numberEnvironment) {
        if (isTimeoutActiveProgram) return;

        if (currentTimer != null) {
            currentTimer.cancel();
            currentTimer.purge();
        }

        switch (numberEnvironment) {
            case 6:
                environmentTitle.setText("Universal");
                environmentImage.setImageResource(R.drawable.universal);
                break;
            case 3:
                environmentTitle.setText("Restaurant");
                environmentImage.setImageResource(R.drawable.restaurant);
                break;
            case 4:
                environmentTitle.setText("Music");
                environmentImage.setImageResource(R.drawable.music);
                break;
            case 0:
                environmentTitle.setText("Quiet");
                environmentImage.setImageResource(R.drawable.quiet);
                break;
            case 1:
                environmentTitle.setText("Noisy");
                environmentImage.setImageResource(R.drawable.noisy);
                break;
            case 2:
                environmentTitle.setText("Speech");
                environmentImage.setImageResource(R.drawable.speech);
                break;
            case 5:
                environmentTitle.setText("Windy");
                environmentImage.setImageResource(R.drawable.windy);
                break;
        }
        _memory = numberEnvironment;
        leftMemory = rightMemory = numberEnvironment;


        if (environmentFragment != null) {
            Log.d(TAG, " set my environmentFragment.checkEnv(numberEnvironment)");
//            environmentFragment.checkEnv(numberEnvironment);
        } else {
            Log.e(TAG, "environment Fragment is null");
        }

        Log.e(TAG, "set mem to " + getNameMemory(numberEnvironment));
        /*vm.setLeftMemory(numberEnvironment);
        Log.e(TAG, " left!");
        vm.setRightMemory(numberEnvironment);
        Log.e(TAG, " right!");*/



        ((GlobalClass) this.getActivity().getApplication()).setNumberEnvironment(numberEnvironment);

        if(!isTimeoutActiveProgram) return;
        currentTimer = new Timer();
        currentTimer.schedule(new TimerTask() {
            @Override
            public void run() {
                isTimeoutActiveProgram = false;
                Log.d(TAG, " You can set again memory!!");
            }
        }, 3000);

    }

//    int get_memory() {return _memory;}\

    private boolean leftAvailable = false, rightAvailable = false, init = false;


    private int leftMemory = -2, rightMemory = -2;
    @Override
    public void onDestroyView() {
        super.onDestroyView();
//        handler.removeCallbacks(connectionCheck); // جلوگیری از memory leak
    }

    public int getCurrentProgram() {
        return currentProgram;
    }

    // متد عمومی برای ست کردن از فرزند
    public void setCurrentProgram(int program) {
        if (currentProgram == program) return;
        isTimeoutActiveProgram = false;
        currentProgram = program;
        // ست کردن روی هر دو دستگاه
        DeviceManager.getInstance().setMemory_left(program);
        DeviceManager.getInstance().setMemory_right(program);

        // آپدیت UI خود HomeFragment
        setEnvironment(program);
        isTimeoutActiveProgram = true;

        // اگر Environment بازه، فوراً UI اون رو هم عوض کن (بدون منتظر موندن notify دستگاه)
        /*if (environmentFragment != null && environmentFragment.isAdded()) {
            environmentFragment.updateDisplayedProgram(program);
        }*/
    }

    /*private void updateCurrentProgram() {
        Integer left = vm.getLeftMemory().getValue();
        Integer right = vm.getRightMemory().getValue();

        // اگر هنوز مقدار نداریم، کاری نکن
        if (left == null && right == null) return;

        int newProgram;
        if (left != null && right != null) {
            // اگر هر دو یکسان بودن → خوبه، اگر نه → left رو master در نظر بگیر
            newProgram = left.equals(right) ? left : left;
        } else {
            newProgram = left != null ? left : right;
        }

        // فقط اگر تغییر کرده بود آپدیت کن (جلوگیری از لوپ)
        if (currentProgram != newProgram) {
            currentProgram = newProgram;
            // اگر Environment بازه، بهش بگو آپدیت شه
            if (environmentFragment != null && environmentFragment.isAdded()) {
                environmentFragment.updateDisplayedProgram(newProgram);
            }
            // اینجا عنوان/عکس محیط خود HomeFragment رو هم آپدیت کن
            setEnvironment(newProgram); // متد خودت
            vm.forceSyncProgram(newProgram);
        }
    }*/

    private void updateCurrentProgram() {
        if (isTimeoutActiveProgram) return;

        Integer left = vm.getLeftMemory().getValue();
        Integer right = vm.getRightMemory().getValue();

        if (left == null && right == null) return;

        int newProgram = (left != null && left != -1) ? left : right;

        if (currentProgram != newProgram) {
            currentProgram = newProgram;
            vm.forceSyncProgram(newProgram);
            setEnvironment(newProgram);
//            if needed
            if (environmentFragment != null && environmentFragment.isAdded()) {
                environmentFragment.updateDisplayedProgram(newProgram);
            }
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
            // گرفتن ID از bundle
        itemId = getArguments().getInt("itemId");

        vm = new ViewModelProvider(requireActivity()).get(SharedViewModel.class);
//        vm.bindToDevices(DeviceManager.getInstance());

        init = false;
            // شروع بررسی اتصال

        vm.isLeftConnected().observe(getViewLifecycleOwner(), c -> {
            leftAvailable = c;
//            Toast.makeText(this.getContext(), "L: " + c, Toast.LENGTH_SHORT).show();

            if (Boolean.FALSE.equals(c) && !rightAvailable && init) {
                requireActivity().runOnUiThread(() -> {
                    // The old toast said "Disconnected or Low Battery" on every
                    // dropped link, conflating BLE timeouts with actual low
                    // battery (logs proved this: 42% battery + GATT status 8
                    // timeout still produced the low-battery message). Decide
                    // by looking at the most recent battery reading we have.
                    Double bL = vm.getLeftBattery().getValue();
                    Double bR = vm.getRightBattery().getValue();
                    final double LOW_BATTERY_THRESHOLD = 15.0;
                    boolean lowBattery =
                            (bL != null && bL >= 0 && bL < LOW_BATTERY_THRESHOLD)
                            || (bR != null && bR >= 0 && bR < LOW_BATTERY_THRESHOLD);
                    String msg = lowBattery
                            ? "Hearing aid battery low"
                            : "Hearing aid disconnected — reconnecting…";
                    Toast.makeText(this.getContext(), msg, Toast.LENGTH_SHORT).show();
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

        vm.getLeftMemory().observe(getViewLifecycleOwner(), left -> {
            Log.d(TAG, "cur mem left => " + getNameMemory(left));
            updateCurrentProgram();
        });
        /*vm.getLeftMemory().observe(getViewLifecycleOwner(), left -> {
            new Timer().schedule(new TimerTask() {
                @Override
                public void run() {
                    new Handler(Looper.getMainLooper()).post(() -> {
                        Log.d(TAG, "mem left: " + left + " => " + getNameMemory(left));
                        updateCurrentProgram();
                    });
                }
            }, 2500);
        });*/

        vm.getRightMemory().observe(getViewLifecycleOwner(), right -> {
            Log.d(TAG, "cur mem right => " + getNameMemory(right));
            updateCurrentProgram();
        });
        /*vm.getRightMemory().observe(getViewLifecycleOwner(), right -> {
            int e = ((GlobalClass) this.getActivity().getApplication()).getNumberEnvironment();
            new Timer().schedule(new TimerTask() {
                @Override
                public void run() {
                    new Handler(Looper.getMainLooper()).post(() -> {
                        Log.d(TAG, "mem right: " + right + " => " + getNameMemory(right));
                        updateCurrentProgram();
                    });
                }
            }, 2500);
        });*/

        /*
        vm.getLeftMemory().observe(getViewLifecycleOwner(), c -> {

            Log.d(TAG, "0- left M: " + c + ", leftMemory: " + leftMemory);
            if (c > 0 && c != leftMemory) {
                Log.d(TAG, "1- left M: " + c + ", leftMemory: " + leftMemory);

                leftMemory = c;
                setEnvironment(c);
                ((GlobalClass) this.getActivity().getApplication()).setNumberEnvironment(c);
                if (rightMemory != leftMemory)
                    vm.setRightMemory(c);
            }
            else if (c < 0) {
                setEnvironment(1);
            }


        });

        vm.getRightMemory().observe(getViewLifecycleOwner(), c -> {
            Log.d(TAG, "0- right M: " + c + ", rightMemory: " + rightMemory);
            if (c > 0 && rightMemory != c)
            {
                Log.d(TAG, "1- right M: " + c + ", rightMemory: " + rightMemory);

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
            else if(c < 0) {
                setEnvironment(1);
            }

        });
        */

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

        environmentFragment = new EnvironmentFragment();
        fragmentTransaction.replace(R.id.env_fragment_container, environmentFragment);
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