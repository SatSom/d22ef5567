package com.pec.cubes;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.WindowManager;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.pec.cubes.HA.DeviceManager;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setContentView(R.layout.activity_splash);

        // Use the splash's 2 s idle to start firstTimeInitialisation +
        // warm-init in parallel. Without this the heavy SDK adaptor + GATT
        // chain only starts in MainActivity.onCreate, after the splash
        // finishes, so the right aid (which the Android BLE stack serializes
        // ~3 s behind the left one) is still mid-handshake when the user
        // taps. firstTimeInitialisation is idempotent and MainActivity calls
        // it too, so this is safe if the user routes around SplashActivity.
        DeviceManager.getInstance().firstTimeInitialisation(getApplicationContext());
        // Self-healing bond pass: if any saved aid is still BOND_NONE in the
        // Android Bluetooth stack (because ConnectionManager.toConnect's
        // createBond() never properly synchronised), trigger the bond now so
        // Android can cache the encrypted GATT services. Next launch the
        // warm-init handshake completes near-instant for that side too.
        DeviceManager.getInstance().ensureSavedAidsBonded(getApplicationContext());
        DeviceManager.getInstance().warmInitSavedPair(getApplicationContext());

        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                // on below line we are
                // creating a new intent
                Intent i = new Intent(SplashActivity.this, MainActivity.class);

                // on below line we are
                // starting a new activity.
                startActivity(i);

                // on the below line we are finishing
                // our current activity.
                finish();
            }
        }, 2000);
    }
}