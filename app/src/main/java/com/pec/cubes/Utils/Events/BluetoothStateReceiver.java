package com.pec.cubes.Utils.Events;

import android.bluetooth.BluetoothAdapter;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BluetoothStateReceiver extends BroadcastReceiver {
    public interface BluetoothStateListener {
        void onBluetoothStateChange(BluetoothState state);
    }
    private BluetoothStateListener listener;

    public enum BluetoothState {
        ON,
        OFF
    }

    public BluetoothStateReceiver(BluetoothStateListener listener) {
        this.listener = listener;
    }


    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (BluetoothAdapter.ACTION_STATE_CHANGED.equals(action)) {
            final int state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR);
            BluetoothState stateEnum = BluetoothState.OFF;
            switch (state) {
                case BluetoothAdapter.STATE_OFF:
                    stateEnum = BluetoothState.OFF;
                    break;
                case BluetoothAdapter.STATE_TURNING_OFF:
                    stateEnum = BluetoothState.OFF;
                    break;
                case BluetoothAdapter.STATE_ON:
                    stateEnum = BluetoothState.ON;
                    break;
                case BluetoothAdapter.STATE_TURNING_ON:
                    stateEnum = BluetoothState.ON;
                    break;
            }

            listener.onBluetoothStateChange(stateEnum);
        }
    }
}

