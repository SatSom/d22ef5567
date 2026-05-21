package com.pec.cubes;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import android.os.Vibrator;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import com.google.android.material.textview.MaterialTextView;
import com.pec.cubes.HA.DeviceManager;
import com.pec.cubes.Utils.VerticalIntSlider;
import com.pec.cubes.devices.SharedViewModel;

import java.util.concurrent.atomic.AtomicInteger;


public class MuteFragment extends Fragment {

    private final String TAG = this.getClass().getName();

    private MaterialTextView volumeTextLeft, volumeTextRight;
    private int leftValueV = -11, rightValueV = -11, defaultValue, diffValue;

    private boolean leftAvailable, rightAvailable;

    private VerticalIntSlider slider;
    private MaterialTextView sliderValueText;

    private SharedViewModel vm;
    private boolean isTracking = false; // جلوگیری از لوپ آپدیت
    int uiDValue = -1;

    private boolean isViewInitialized = false; // پرچم برای جلوگیری از دوباره اجرا شدن

    private View rootView;
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        if (rootView == null)
        {
            rootView = inflater.inflate(R.layout.fragment_mute, container, false);
            slider = rootView.findViewById(R.id.slider);
            sliderValueText = rootView.findViewById(R.id.volumeText);
            volumeTextLeft = rootView.findViewById(R.id.volumeTextLeft);
            volumeTextRight = rootView.findViewById(R.id.volumeTextRight);

            isViewInitialized = false;

            // Default UI
            leftValueV = getLeftVolumeInGlobal();
            rightValueV = getRightVolumeInGlobal();
            uiDValue = Math.max(getLeftVolumeInGlobal(), getRightVolumeInGlobal());
            sliderValueText.setText(String.valueOf(uiDValue));


            vm = new ViewModelProvider(requireActivity()).get(SharedViewModel.class);
            vm.bindToDevices(DeviceManager.getInstance());

            vm.isLeftConnected().observe(getViewLifecycleOwner(), c -> leftAvailable = c);
            vm.isRightConnected().observe(getViewLifecycleOwner(), c -> rightAvailable = c);

            slider.setOnValueChangeListener(new VerticalIntSlider.OnValueChangeListener() {
                @Override
                public void onStartTrackingTouch(VerticalIntSlider view) {

                    isTracking = true;
                    diffValue = view.getValue();
                    Log.v(TAG, "onStartTrackingTouch diff value: " + diffValue);

                    if (leftValueV != rightValueV)
                    {
                        if(leftAvailable)  fadeIn(volumeTextLeft);
                        if(rightAvailable) fadeIn(volumeTextRight);
                    }
                }

                @Override
                public void onValueChanging(VerticalIntSlider view, int value, boolean fromUser) {

                    if (!fromUser) return;

                    int delta = value - diffValue;      // چند واحد جابجا شد؟

                    if (delta == 0) return;            // تغییری نکرده

                    // Apply the FULL delta to both sides so the per-side
                    // counters stay in sync with the slider's actual value -
                    // preserving the left/right offset the user set earlier.
                    // The previous code did ++/-- once per onValueChanging
                    // event regardless of delta magnitude; if the user
                    // swiped fast (e.g. 5 -> 9 in one event, delta=4),
                    // leftValueV only advanced to 6 and we wrote 6 to the
                    // aid on release, snapping the slider visually from 9
                    // back to 6.
                    leftValueV  += delta;
                    rightValueV += delta;

                    // کلمپ داخل بازه 1..10
                    leftValueV  = Math.min(Math.max(leftValueV,  1), 10);
                    rightValueV = Math.min(Math.max(rightValueV, 1), 10);

                    volumeTextLeft.setText(String.valueOf(leftValueV));
                    volumeTextRight.setText(String.valueOf(rightValueV));

                    diffValue = value; // مرجع را با آخرین مقدار به‌روز کن

                    sliderValueText.setText(String.valueOf(value));

                    Log.v(TAG, "*- set l: " + leftValueV + ", set R: " + rightValueV);
                }

                @Override public void onValueChangeFinished(VerticalIntSlider v, int value) {

                    isTracking = false;
                    Vibrator vib = requireContext().getSystemService(Vibrator.class);
                    if (vib!=null) vib.vibrate(75);

                    Log.v(TAG, "finished -> set l: " + leftValueV + ", set R: " + rightValueV);

                    applyValueToAvailableSides(); // برای هر سمعکِ در دسترس بنویس
                }
            });
        }


        return rootView;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (!isViewInitialized) {
            // اینجا فقط یک بار اجرا میشه

            // مشاهده‌ی ولوم‌ها
            vm.getLeftVolume().observe(getViewLifecycleOwner(), v -> {
                leftValueV = v;
                setLeftVolumeInGlobal(v);
                renderMax();
            });
            vm.getRightVolume().observe(getViewLifecycleOwner(), v -> {
                rightValueV = v;
                setRightVolumeInGlobal(v);
                renderMax();
            });

            // اختیاری: اگر وضعیت اتصال داری، می‌توانی برای نمایش بهتر از آن هم استفاده کنی
            // vm.isLeftConnected().observe(getViewLifecycleOwner(), c -> renderMax());
            // vm.isRightConnected().observe(getViewLifecycleOwner(), c -> renderMax());

            isViewInitialized = true;
        }

    }



    /** محاسبه و نمایش max دو ولوم، با رعایت -1 (نامعتبر) و جلوگیری از لوپ */
    private void renderMax() {
        int max = maxNonNegative(leftValueV, rightValueV);

        boolean ok = (max >= 0);
        slider.setEnabled(ok);
        sliderValueText.setText(ok ? String.valueOf(max) : "—");

        if (!isTracking && ok) {
            float current = slider.getValue();
            if (Math.round(current) != max) {
                slider.setValue(max);
                if (leftValueV != getLeftVolumeInGlobal() || rightValueV != getRightVolumeInGlobal())
                {
                    Log.i(TAG, leftValueV  + " l: " + getLeftVolumeInGlobal() + ", r: " + getRightVolumeInGlobal() + ", " + rightValueV);
                    toast(".:Synced:.");

                    uiDValue = max;
                }
            }
        }
        if (!ok) {
            // هیچ‌کدام قابل‌خواندن نیستند: اسلایدر را خاکستری/غیرفعال نگه دار
            // می‌توانی یک پیام نرم هم نشان بدهی
        }
    }

    /** وقتی کاربر رها کرد: برای هر سمتِ در دسترس بنویس */
    private void applyValueToAvailableSides() {
        boolean wroteAny = false;

        fadeOut(volumeTextLeft);
        fadeOut(volumeTextRight);

        if (leftAvailable && leftValueV >= 0) {
            setLeftVolumeInGlobal(leftValueV);
            boolean ok = vm.setLeftVolume(leftValueV);
            wroteAny = wroteAny || ok;
        }
        if (rightAvailable && rightValueV >= 0) {
            setRightVolumeInGlobal(rightValueV);
            boolean ok = vm.setRightVolume(rightValueV);
            wroteAny = wroteAny || ok;
        }

        if (!wroteAny) {
            toast("There is no any HA");
        } else {
            // Optimistic UI: مقدارهای کشی را هم بروز می‌کنی؟ (اختیاری، اگر ViewModel این کار را می‌کند لازم نیست)
            // valueText.setText(String.valueOf(v));
        }
    }

    /** max با نادیده‌گرفتن مقادیر منفی */
    private int maxNonNegative(Integer a, Integer b) {
        int aa = (a == null ? -1 : a);
        int bb = (b == null ? -1 : b);
        if (aa < 0 && bb < 0) return -1;
        if (aa < 0) return bb;
        if (bb < 0) return aa;
        return Math.max(aa, bb);
    }

    private void toast(String msg) {
        Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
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

    private int getLeftVolumeInGlobal()
    {
        return ((GlobalClass) this.getActivity().getApplication()).getLeftVolume();
    }
    private int getRightVolumeInGlobal()
    {
        return ((GlobalClass) this.getActivity().getApplication()).getRightVolume();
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