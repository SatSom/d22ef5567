package com.pec.cubes.devices;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.pec.cubes.HA.DeviceManager;

import java.util.concurrent.atomic.AtomicBoolean;

public class SharedViewModel extends ViewModel {
    private final MutableLiveData<Integer> leftVolume = new MutableLiveData<>(-1);
    private final MutableLiveData<Integer> rightVolume = new MutableLiveData<>(-1);

    private final MutableLiveData<Double> leftBattery = new MutableLiveData<>(-1.0);
    private final MutableLiveData<Double> rightBattery = new MutableLiveData<>(-1.0);
    private final MutableLiveData<Boolean> leftConnected = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> rightConnected = new MutableLiveData<>(false);

    private final MutableLiveData<Integer> leftMemory = new MutableLiveData<>(-1);
    private final MutableLiveData<Integer> rightMemory = new MutableLiveData<>(-1);


    private final MutableLiveData<Integer> currentProgramLive = new MutableLiveData<>(7);

    public LiveData<Integer> getCurrentProgramLive() { return currentProgramLive; }

    public void forceSyncProgram(int program) {
        currentProgramLive.postValue(program);
    }
    private void syncMemoryIfNeeded() {
        Integer left = leftMemory.getValue();
        Integer right = rightMemory.getValue();

        if (left != null && right != null && left != -1 && right != -1 && !left.equals(right)) {
            Log.w("SharedVM", "Memory desync detected! Syncing right to left: " + left);
            // فقط right را با left همگام می‌کنیم (left را master در نظر می‌گیریم)
            DeviceManager.getInstance().setMemory_right(left);
            // UI را هم فوراً به مقدار صحیح می‌بریم
            forceSyncProgram(left);
        }
    }


    private final MutableLiveData<Integer> leftMemoryEC = new MutableLiveData<>(-1);
    private final MutableLiveData<Integer> rightMemoryEC = new MutableLiveData<>(-1);

    public LiveData<Integer> getLeftMemory()  { return leftMemory; }
    public LiveData<Integer> getRightMemory() { return rightMemory; }

    public LiveData<Integer> getLeftMemoryEC()  { return leftMemoryEC; }
    public LiveData<Integer> getRightMemoryEC() { return rightMemoryEC; }

    public LiveData<Double> getLeftBattery()  { return leftBattery; }
    public LiveData<Double> getRightBattery() { return rightBattery; }

    public LiveData<Integer> getLeftVolume()  { return leftVolume; }
    public LiveData<Integer> getRightVolume() { return rightVolume; }
    public LiveData<Boolean> isLeftConnected(){ return leftConnected; }
    public LiveData<Boolean> isRightConnected(){ return rightConnected; }

    private boolean alreadyBound = false;

    public synchronized void bindToDevices(DeviceManager dm) {
        if (alreadyBound) return;            // جلوی تکرار
        dm.leftVolumeLive().observeForever(v -> leftVolume.postValue(v));
        dm.rightVolumeLive().observeForever(v -> rightVolume.postValue(v));
//        dm.leftMemoryLive().observeForever(v -> leftMemory.postValue(v));
//        dm.rightMemoryLive().observeForever(v -> rightMemory.postValue(v));
        dm.leftMemoryLive().observeForever(v -> {
            leftMemory.postValue(v);
            syncMemoryIfNeeded();
        });
dm.rightMemoryLive().observeForever(v -> {
            rightMemory.postValue(v);
            syncMemoryIfNeeded();
        });

        dm.leftMemoryECLive().observeForever(v -> leftMemoryEC.postValue(v));
        dm.rightMemoryECLive().observeForever(v -> rightMemoryEC.postValue(v));
        dm.leftConnectedLive().observeForever(v -> leftConnected.postValue(v));
        dm.rightConnectedLive().observeForever(v -> rightConnected.postValue(v));
        dm.leftBatteryLive().observeForever(v -> leftBattery.postValue(v));
        dm.rightBatteryLive().observeForever(v -> rightBattery.postValue(v));
        alreadyBound = true;
    }



    /*
    // call in Fragment.onViewCreated once:
    public void bindToDevices(DeviceManager dm) {
        dm.leftVolumeLive().observeForever(leftVolume::postValue);
        dm.rightVolumeLive().observeForever(rightVolume::postValue);
        dm.leftConnectedLive().observeForever(leftConnected::postValue);
        dm.rightConnectedLive().observeForever(rightConnected::postValue);
    }*/

    // API برای نوشتن (الان فقط در finish صدا می‌زنی؛ پس بدون debounce)
    public boolean setLeftVolume(int v)  { return DeviceManager.getInstance().setVolumeHA_left(v); }
    public boolean setRightVolume(int v) { return DeviceManager.getInstance().setVolumeHA_right(v); }

    public boolean setLeftMemory(int v)  { return DeviceManager.getInstance().setMemory_left(v); }
    public boolean setRightMemory(int v) { return DeviceManager.getInstance().setMemory_right(v); }

    // اگر بعداً خواستی هنگام کشیدن هم بنویسی:
    // public void setLeftVolumeDebounced(int v) { /* debounce 200ms و فقط آخرین مقدار */ }
}
