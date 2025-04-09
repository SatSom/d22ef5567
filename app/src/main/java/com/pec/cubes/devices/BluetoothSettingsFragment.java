package com.pec.cubes.devices;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;

import android.animation.ObjectAnimator;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager.widget.ViewPager;
import androidx.viewpager2.widget.ViewPager2;

import android.transition.Visibility;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Adapter;
import android.widget.TextView;
import android.widget.Toast;

import com.airbnb.lottie.LottieAnimationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.pec.cubes.R;
import com.pec.cubes.Utils.Events.BluetoothStateReceiver;
import com.pec.cubes.databinding.FragmentBluetoothSettingsBinding;


public class BluetoothSettingsFragment extends Fragment implements BluetoothStateReceiver.BluetoothStateListener {

    private BluetoothStateReceiver bluetoothStateReceiver;

    TabLayout tabLayout;
    ViewPager2 viewPager;
    TextView titleBluetooth, bluetoothDescription;
    LottieAnimationView bluetoothLottie;
    MaterialButton bluetoothSettings;


    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        View rootView = inflater.inflate(R.layout.fragment_bluetooth_settings, container, false);

        bluetoothStateReceiver = new BluetoothStateReceiver(this);
        IntentFilter filter = new IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED);
        getContext().registerReceiver(bluetoothStateReceiver, filter);

        tabLayout = rootView.findViewById(R.id.tab_layout);
        viewPager = rootView.findViewById(R.id.viewpager);
        titleBluetooth = rootView.findViewById(R.id.titleBluetoothTextView);
        bluetoothDescription = rootView.findViewById(R.id.bluetoothDescriptionTextView);
        bluetoothLottie = rootView.findViewById(R.id.lottieBluetooth);

        viewPager.setAdapter(new ViewPager_bluetoothSettingAdaptor(getActivity()));

        MaterialButton backBtn = rootView.findViewById(R.id.backBtn);
        backBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                getParentFragmentManager().popBackStack();
            }
        });

        bluetoothSettings = rootView.findViewById(R.id.settingsBtn);
        bluetoothSettings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intentOpenBluetoothSettings = new Intent();
                intentOpenBluetoothSettings.setAction(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS);
                startActivity(intentOpenBluetoothSettings);
            }
        });

        new TabLayoutMediator(tabLayout, viewPager,
                (tab, position) -> tab.setText("Item " + (position + 1))
        ).attach();

        //-----------------------------------------------------------------------------














        return rootView;
    }


    @Override
    public void onStart() {
        super.onStart();

        BluetoothAdapter mBluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        if (mBluetoothAdapter == null) {
            Toast.makeText(getContext(), "Device does not support Bluetooth", Toast.LENGTH_SHORT).show();
        } else if (!mBluetoothAdapter.isEnabled()) {

//            if (viewPager.getVisibility() == GONE) return;

            viewPager.setVisibility(GONE);
            tabLayout.setVisibility(GONE);
            changeButtonTextSmoothly(bluetoothSettings, "Bluetooth Settings");
            titleBluetooth.setVisibility(VISIBLE);
            bluetoothDescription.setVisibility(VISIBLE);
            bluetoothLottie.setVisibility(VISIBLE);
        } else {

//            if (titleBluetooth.getVisibility() == GONE) return;

            viewPager.setVisibility(VISIBLE);
            tabLayout.setVisibility(VISIBLE);
            changeButtonTextSmoothly(bluetoothSettings, "Go to Settings");
            titleBluetooth.setVisibility(GONE);
            bluetoothDescription.setVisibility(GONE);
            bluetoothLottie.setVisibility(GONE);
        }
    }

    @Override
    public void onDestroy() {
        if (bluetoothStateReceiver != null) {
            requireActivity().unregisterReceiver(bluetoothStateReceiver);
            bluetoothStateReceiver = null;
        }
        super.onDestroy();
    }

    private void changeButtonTextSmoothly(MaterialButton button, String newText) {
        ObjectAnimator fadeOut = ObjectAnimator.ofFloat(button, "alpha", 1f, 0f);
        fadeOut.setDuration(300); // Duration for fade out
        fadeOut.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                button.setText(newText); // Set the new text after fade out
                ObjectAnimator fadeIn = ObjectAnimator.ofFloat(button, "alpha", 0f, 1f);
                fadeIn.setDuration(300); // Duration for fade in
                fadeIn.start();
            }
        });
        fadeOut.start();
    }

    @Override
    public void onBluetoothStateChange(BluetoothStateReceiver.BluetoothState state) {
        if (state == BluetoothStateReceiver.BluetoothState.ON)
        {
            if (titleBluetooth.getVisibility() == GONE) return;

            viewPager.setVisibility(VISIBLE);
            tabLayout.setVisibility(VISIBLE);
            changeButtonTextSmoothly(bluetoothSettings, "Go to Settings");
            titleBluetooth.setVisibility(GONE);
            bluetoothDescription.setVisibility(GONE);
            bluetoothLottie.setVisibility(GONE);
        }
        else {

            if (viewPager.getVisibility() == GONE) return;

            viewPager.setVisibility(GONE);
            tabLayout.setVisibility(GONE);
            changeButtonTextSmoothly(bluetoothSettings, "Bluetooth Settings");
            titleBluetooth.setVisibility(VISIBLE);
            bluetoothDescription.setVisibility(VISIBLE);
            bluetoothLottie.setVisibility(VISIBLE);
        }
    }
}