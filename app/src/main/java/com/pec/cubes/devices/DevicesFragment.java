package com.pec.cubes.devices;

import static androidx.core.content.ContextCompat.registerReceiver;
import static com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions.withCrossFade;
import static com.pec.cubes.MainActivity.clicked;

import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattService;
import android.os.Bundle;


import androidx.fragment.app.*;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;

import android.os.Handler;
import android.os.Looper;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Space;
import android.widget.Toast;

import com.clj.fastble.BleManager;
import com.clj.fastble.callback.BleReadCallback;
import com.clj.fastble.callback.BleWriteCallback;
import com.clj.fastble.data.BleDevice;
import com.clj.fastble.exception.BleException;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.pec.cubes.HA.ConnectionManager;
import com.pec.cubes.HA.DeviceManager;
import com.pec.cubes.R;

import java.util.ArrayList;
import java.util.List;

/**
 * A simple {@link Fragment} subclass.
 * create an instance of this fragment.
 */
public class DevicesFragment extends Fragment {

    private String TAG = DevicesFragment.class.getName();

    View rootView;

    private String knownSerialNumber = "14012402"; // سریال نامبر دستگاه که می‌دانید
    private boolean readyPermissions = false;

    ShapeableImageView imageView;

    public int getImage(String imageName) {

        int drawableResourceId = this.getResources()
                .getIdentifier(imageName, "drawable", this.getActivity()
                        .getPackageName());
        return drawableResourceId;
    }


    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        rootView = inflater.inflate(R.layout.fragment_devices, container, false);
//        SubsamplingScaleImageView imageView = (SubsamplingScaleImageView) rootView.findViewById(R.id.hearingAids);
//        imageView.setImage(ImageSource.resource(R.drawable.hearing_aid));
//        rootView = ConnectionManager.getInstance().setupWithFragmentView(
//                this, inflater, container, savedInstanceState,
//                R.layout.fragment_devices, this.);

        imageView = rootView.findViewById(R.id.hearingAids);
        MaterialButton pairBtn = rootView.findViewById(R.id.pairDeviceBtn);

        pairBtn.setOnClickListener(v -> switchToNewFragment());

        DeviceManager.getInstance().createModelAndItemQ30(getContext());

        rootView.post(() -> {

            if (!DeviceManager.getInstance().getModels().isEmpty())
            {
//                ConnectionManager.getInstance().toConnect(DeviceManager.getInstance().getModels()
//                        .get(0).getLeftDeviceData().getAddress());
//                ConnectionManager.getInstance().toConnect(DeviceManager.getInstance().getModels()
//                        .get(0).getRightDeviceData().getAddress());
                switchToNewFragment();
            }
        });

        return rootView;
    }

//    @Override
//    protected void onPermissionOrConnectivityChanged(boolean isReady) {
//
//    }

    private void switchToNewFragment()
    {

        clicked();
//        if (!this.readyPermissions) return;
//        connectionManager.unregisterReceivers();
        NavController navController = Navigation.findNavController(rootView);
        navController.navigate(R.id.action_devicesFragment_to_deviceListFragment);
    }

    private void setDimensions(Space view, int width, int height){
        android.view.ViewGroup.LayoutParams params = view.getLayoutParams();
        params.width = width;
        params.height = height;
        view.setLayoutParams(params);
    }


//    @Override
//    public void onStart() {
//        super.onStart();
//        connectionManager.registerReceivers();
//    }
//
//    @Override
//    public void onStop() {
//        super.onStop();
//        connectionManager.unregisterReceivers();
//    }
//@Override
//public void onResume() {
//    super.onResume();
//    // Check permissions, Bluetooth and GPS
//    readyPermissions = connectionManager.check_Permissions_BluetoothAndGPS();
//
//    // If permissions were ready but now they're not, notify child classes
//    if (wasConnected && !readyPermissions) {
//        onPermissionOrConnectivityChanged(false);
//        wasConnected = false;
//    }
//}



}