/*
----------------------------------------------------------------------------
Copyright (c) 2021 Semiconductor Components Industries, LLC
(d/b/a onsemi). All Rights Reserved.

This code is the property of onsemi and may not be redistributed
in any form without prior written permission from onsemi. The
terms of use and warranty for this code are covered by contractual
agreements between onsemi and the licensee.
----------------------------------------------------------------------------
GattManager.java
- GATT Manager class 
----------------------------------------------------------------------------
*/

/*
 * Copyright 2015 Nordic Semiconductor
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.pec.cubes.Utils;

import android.os.Handler;
import android.os.HandlerThread;
import android.util.Log;

import com.ark.ArkException;
import com.ark.Event;
import com.ark.EventHandler;
import com.ark.EventType;
import com.ark.ProductManager;
import com.pec.cubes.Utils.Events.BLEAdapterEvent;
import com.pec.cubes.Utils.Events.ConnectionEvents.ConnectionStateChangedEvent;
import com.pec.cubes.Utils.Events.CurrentMemoryCharacteristicChangedEvent;
import com.pec.cubes.Utils.Events.ScanEvent;
import com.pec.cubes.Utils.Events.VolumeEvents.VolumeChangeEvent;
import com.pec.cubes.Utils.EventsHadlers.EventBus;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;


/**
 * GattManager class handles queuing/sending/receiving GATT operations, there is only one manager
 * which handles synchronization between the left and right hearing aids.
 **/
public class SDKEventManager {


    private static final String TAG = SDKEventManager.class.getName();
    private static final SDKEventManager singleton = new SDKEventManager();
    private static final int DEVICE_MAC = 0;
    private static final int OBJ_ONE = 0;
    private static final int OBJ_TWO = 1;
    private static EventHandler eventHandler;
    private static ProductManager productManager;

    /** Dedicated background thread driving the SDK event loop. Replaces the
     *  previous AsyncTask.execute() pool which shared low-priority threads
     *  with every other AsyncTask in the JVM and could be starved when the
     *  app was busy. A named, dedicated HandlerThread guarantees the SDK's
     *  inbound event pipe drains promptly, which the SDK's internal write
     *  scheduling depends on. Ported from the stable Cube-build-7822bca
     *  reference (HA/BleSyncService.startEventLoop). */
    private HandlerThread eventThread;
    private Handler eventLoopHandler;
    private volatile boolean eventLoopRunning;


    public static SDKEventManager instance() {
        return singleton;
    }

    public void setProductManager(ProductManager productManager) throws ArkException {
        SDKEventManager.productManager = productManager;
        try {
            eventHandler = SDKEventManager.productManager.getEventHandler();
        } catch (ArkException e) {
            e.printStackTrace();
        }
    }

    public void execute() {
        // Idempotent: if the event loop is already running (e.g. firstTimeInitialisation
        // is called again from MainActivity after the FG service already started it),
        // skip a second start.
        if (eventThread != null) return;
        eventLoopRunning = true;
        eventThread = new HandlerThread("sdk-event-loop");
        eventThread.start();
        eventLoopHandler = new Handler(eventThread.getLooper());

        Runnable runnable = new Runnable() {
            @Override
            public void run() {
                try {

                    while (eventLoopRunning) {
                        Event event = eventHandler.getEvent();
                        EventType type = event.getType();
                        Log.i(TAG, event.getType().name());
                        Log.i(TAG, event.getData());

                        JSONObject jsonObject = new JSONObject(event.getData());
                        JSONArray jsonEvent = jsonObject.getJSONArray("Event");
                        JSONObject deviceMAC = jsonEvent.getJSONObject(DEVICE_MAC);
                        switch (type) {

                            case kActiveEvent:
                                JSONObject bleAdaptorEventJSONObject = jsonEvent.getJSONObject(OBJ_ONE);
                                EventBus.postEvent(BLEAdapterEvent.class.getName(), new BLEAdapterEvent(bleAdaptorEventJSONObject.getInt("IsActive")));
                                Log.i(TAG, type.name());
                                Log.i(TAG, event.getData());
                                break;
                            case kScanEvent:
                                Log.i(TAG, type.name());
                                Log.i(TAG, event.getData());
                                EventBus.postEvent(ScanEvent.class.getSimpleName(), new ScanEvent(event.getData()));
                                break;
                            case kConnectionEvent:
                                JSONObject deviceConnStat = jsonEvent.getJSONObject(OBJ_TWO);
                                EventBus.postEvent(ConnectionStateChangedEvent.class.getName(), new ConnectionStateChangedEvent(deviceMAC.getString("DeviceID"), deviceConnStat.getInt("ConnectionState")));
                                Log.i(TAG, type.name());
                                Log.i(TAG, event.getData());
                                break;
                            case kBatteryEvent:
                                JSONObject deviceBatteryLevel = jsonEvent.getJSONObject(OBJ_TWO);
//                                EventBus.postEvent(BatteryStateChangedEvent.class.getName(), new BatteryStateChangedEvent(deviceMAC.getString("DeviceID"), deviceBatteryLevel.getInt("BatteryLevel")));
                                Log.i(TAG, type.name());
                                Log.i(TAG, event.getData());
                                break;
                            case kVolumeEvent:
                                Log.i(TAG, type.name());
                                Log.i(TAG, event.getData());
                                JSONObject volume = jsonEvent.getJSONObject(OBJ_TWO);
                                EventBus.postEvent(VolumeChangeEvent.class.getName(), new VolumeChangeEvent(deviceMAC.getString("DeviceID"), (byte) volume.getInt("VolumeLevel")));
                                break;
                            case kMemoryEvent:
                                Log.i(TAG, type.name());
                                Log.i(TAG, event.getData());
                                JSONObject memory = jsonEvent.getJSONObject(OBJ_TWO);
                                EventBus.postEvent(CurrentMemoryCharacteristicChangedEvent.class.getName(), new CurrentMemoryCharacteristicChangedEvent(deviceMAC.getString("DeviceID"), (byte) memory.getInt("CurrentMemory")));
                                break;
                        }

                    }
                } catch (ArkException e) {
                    Log.e(TAG, e.getMessage());
                } catch (JSONException e) {
                    Log.e(TAG, e.getMessage());
                } catch (Throwable t) {
                    // Defensive: keep the loop alive on unexpected SDK throwables.
                    Log.e(TAG, "SDK event loop caught throwable; continuing: " + t.getMessage());
                }
            }
        };
        eventLoopHandler.post(runnable);
    }

    /** Stops the dedicated event loop thread cleanly. Called from
     *  BleSyncService.onDestroy via DeviceManager when the service shuts
     *  down. No-op if the loop was never started. */
    public void shutdown() {
        eventLoopRunning = false;
        try {
            if (eventHandler != null) eventHandler.exit();   // unblock getEvent()
        } catch (Throwable ignored) {}
        if (eventThread != null) {
            eventThread.quitSafely();
            try { eventThread.join(2000L); } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
            }
            eventThread = null;
            eventLoopHandler = null;
        }
    }
}