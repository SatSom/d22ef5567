package com.pec.cubes.devices;

import static androidx.core.content.ContextCompat.registerReceiver;
import static com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions.withCrossFade;
import android.Manifest;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;


import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.*;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;

import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Space;
import android.widget.Toast;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.pec.cubes.HA.ConnectionManager;
import com.pec.cubes.R;
import com.pec.cubes.Utils.BasePermissionFragment;

import org.aviran.cookiebar2.CookieBar;

import java.util.ArrayList;
import java.util.List;

/**
 * A simple {@link Fragment} subclass.
 * create an instance of this fragment.
 */
public class DevicesFragment extends Fragment {

    private String TAG = DevicesFragment.class.getName();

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
        View rootView = inflater.inflate(R.layout.fragment_devices, container, false);
//        SubsamplingScaleImageView imageView = (SubsamplingScaleImageView) rootView.findViewById(R.id.hearingAids);
//        imageView.setImage(ImageSource.resource(R.drawable.hearing_aid));
//        rootView = ConnectionManager.getInstance().setupWithFragmentView(
//                this, inflater, container, savedInstanceState,
//                R.layout.fragment_devices, this.);

        imageView = rootView.findViewById(R.id.hearingAids);
        MaterialButton pairBtn = rootView.findViewById(R.id.pairDeviceBtn);

        /*pairBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                FragmentTransaction transaction =getChildFragmentManager().beginTransaction();
                transaction.setCustomAnimations(R.anim.enter_from_right, R.anim.exit_to_left, R.anim.enter_from_left, R.anim.exit_to_right);
                transaction.replace(R.id.fragmentPair, new BluetoothSettingsFragment(), "Bluetooth Setting");
                transaction.addToBackStack("Bluetooth Setting");
                transaction.commit();
            }
        });*/

        pairBtn.setOnClickListener(v -> switchToNewFragment());
        /*
        //! load image
        DrawableCrossFadeFactory factory =
                new DrawableCrossFadeFactory.Builder().setCrossFadeEnabled(true).build();
        Glide.with(this)
                .load(getImage("hearing_aid"))
                .transition(withCrossFade(factory))
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .skipMemoryCache( false )
                .placeholder(R.color.backgroundColor)
                .into(imageView);
        */
        return rootView;
    }

    private void switchToNewFragment()
    {
//        if (!this.readyPermissions) return;
        NavController navController = Navigation.findNavController(this.getView());
        navController.navigate(R.id.action_devicesFragment_to_deviceListFragment);
    }

    private void setDimensions(Space view, int width, int height){
        android.view.ViewGroup.LayoutParams params = view.getLayoutParams();
        params.width = width;
        params.height = height;
        view.setLayoutParams(params);
    }
}