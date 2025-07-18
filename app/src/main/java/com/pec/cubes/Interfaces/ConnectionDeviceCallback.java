package com.pec.cubes.Interfaces;

import java.util.concurrent.atomic.AtomicBoolean;

public interface ConnectionDeviceCallback {
//    void onConnectionResult(boolean connected, String mac);
    void onSuccess();

    void onDeepSuccess();
    void onFailure(String errorMessage);
}
