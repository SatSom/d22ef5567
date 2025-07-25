package com.pec.cubes.devices;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

public class SharedViewModel extends ViewModel {
    private final MutableLiveData<HA_ItemModel> currentItem = new MutableLiveData<>();

    public void setCurrentItem(HA_ItemModel item) {
        currentItem.setValue(item);
    }

    public LiveData<HA_ItemModel> getCurrentItem() {
        return currentItem;
    }

    public void updateConnectionState(boolean connected) {
        HA_ItemModel item = currentItem.getValue();
        if (item != null) {
//            item.setConnected(connected);
            currentItem.setValue(item); // تا LiveData دوباره notify بشه
        }
    }
}
