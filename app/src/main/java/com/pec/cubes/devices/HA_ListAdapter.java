package com.pec.cubes.devices;

import static android.view.View.INVISIBLE;
import static android.view.View.VISIBLE;

import android.content.Context;
import android.transition.Visibility;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.Observer;

import com.google.android.material.button.MaterialButton;
import com.pec.cubes.HA.Device;
import com.pec.cubes.R;

import java.util.List;

import iam.thevoid.batteryview.BatteryView;

public class HA_ListAdapter extends BaseAdapter {

    private final Context context;
    private final List<HA_ItemModel> list;
    private final LifecycleOwner lifecycleOwner;

    private String TAG = getClass().getName();

    private OnItemClickListener listener;

    // اجرای این متد موقع تغییر وضعیت دستگاه‌ها
//    @Override
//    public void onDeviceUpdated(Device device) {
//        if (!device.isConnected()) {
//            Toast.makeText(context, device.getName() + " قطع شد!", Toast.LENGTH_SHORT).show();
//        }
//        notifyDataSetChanged(); // ساده‌ترین حالت، برای به‌روزرسانی کل لیست
//    }


    public interface OnItemClickListener {
        void onItemClick(HA_ItemModel item, int position);
//        void onSerialButtonClick(HA_ItemModel item, int position);

//        void onRequestDisconnectOthers(HA_ItemModel currentItem);
    }

    public HA_ListAdapter(Context context, List<HA_ItemModel> haItemList, LifecycleOwner owner) {
        this.context = context;
        this.list = haItemList;
        this.lifecycleOwner = owner;

        // ثبت شدن در لیست لیسنرها برای آپدیت شدن هنگام تغییر وضعیت Device
//        DeviceManager.getInstance().addStatusListener(listener);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    @Override
    public int getCount() {
        return list.size();
    }

    @Override
    public Object getItem(int position) {
        return list.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;

        if (convertView == null) {

            HA_ItemModel item = list.get(position);

            Log.d(TAG, "item.getName() : " + item.getName());
            if (item.getName().equals("Q30"))
                convertView = LayoutInflater.from(context).inflate(R.layout.ha_2device_q30, parent, false);
            else
                convertView = LayoutInflater.from(context).inflate(R.layout.ha_2device, parent, false);

            convertView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onItemClick(item, position);
                }
            });

            holder = new ViewHolder();
            holder.itemLayout = convertView.findViewById(R.id.root_haItem);
            holder.tvStatus = convertView.findViewById(R.id.status_tv);
            holder.btnSerialNumber = convertView.findViewById(R.id.sn_btn);
            holder.tvLeftSerialNumber = convertView.findViewById(R.id.serialNumberLeft_tv);
            holder.tvRightSerialNumber = convertView.findViewById(R.id.serialNumberRight_tv);
            holder.leftBattery = convertView.findViewById(R.id.leftBattery);
            holder.rightBattery = convertView.findViewById(R.id.rightBattery);
            holder.tvLeftBattery = convertView.findViewById(R.id.leftBattery_tv);
            holder.tvRightBattery = convertView.findViewById(R.id.rightBattery_tv);
            holder.imgLeft = convertView.findViewById(R.id.q10Left_imageView);
            holder.imgRight = convertView.findViewById(R.id.q10Right_imageView);

            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
            // حذف observerهای قبلی
            removeObservers(holder);
        }

        HA_ItemModel item = list.get(position);
        holder.item = item;

        // تنظیم وضعیت آیتم
//        updateItemStatus(holder, item);

        setupObservers(holder, item);

        // کلیک روی آیتم
//        holder.itemLayout.setOnClickListener(v -> {
//            if (listener != null) {
//                listener.onItemClick(item, position);
//            }
//            if (!item.isLeftConnected() || !item.isRightConnected()) {
//                listener.onItemClick(item, position); // اتصال جدید
//                listener.onRequestDisconnectOthers(item); // قطع بقیه
//            }
//        });

        // کلیک روی دکمه سریال
//        holder.btnSerialNumber.setOnClickListener(v -> {
//            if (listener != null) {
//                listener.onSerialButtonClick(item, position);
//            }
//        });

        return convertView;
    }

    private void setupObservers(ViewHolder holder, HA_ItemModel item) {
        Device left = item.getLeftDevice();
        Device right = item.getRightDevice();

        // Observer برای باتری چپ
        holder.leftBatteryObserver = level -> {
            int safeLevel = (level != null) ? (int) Math.round(level) : 0;
            if (level == null || safeLevel <= 0)
            {
                holder.leftBattery.setVisibility(INVISIBLE);
                holder.tvLeftBattery.setAlpha(0);
            }
            else {
                holder.leftBattery.setVisibility(VISIBLE);
                holder.tvLeftBattery.setAlpha(1);
                holder.leftBattery.setBatteryLevel(safeLevel);
                holder.tvLeftBattery.setText(safeLevel + "%");
            }
        };
        left.getBatteryLevel().observe(lifecycleOwner, holder.leftBatteryObserver);

        // Observer برای باتری راست
        holder.rightBatteryObserver = level -> {
            int safeLevel = (level != null) ? (int) Math.round(level) : 0;
            if (level == null || safeLevel <= 0)
            {
                holder.rightBattery.setVisibility(INVISIBLE);
                holder.tvRightBattery.setAlpha(0);
            }
            else {
                holder.rightBattery.setVisibility(VISIBLE);
                holder.tvRightBattery.setAlpha(1);
                holder.rightBattery.setBatteryLevel(safeLevel);
                holder.tvRightBattery.setText(safeLevel + "%");
            }
        };
        right.getBatteryLevel().observe(lifecycleOwner, holder.rightBatteryObserver);

        // Observer برای اتصال چپ
//        holder.leftConnectionObserver = connected -> {
//            Log.d(TAG, " is left connect? " + connected);
//            holder.imgLeft.setAlpha(connected ? 1.0f : 0.3f);
//            holder.leftConnected = connected;
//            notifyDataSetChanged();
//        };
//        left.getConnectionStatus().observe(lifecycleOwner, holder.leftConnectionObserver);
        left.getConnectionStatus().observe(lifecycleOwner, connected -> {
            Log.d(TAG, " is left connect? " + connected);
            holder.imgLeft.setAlpha(connected ? 1.0f : 0.3f);
            holder.leftConnected = connected;
            updateConnectionStatus(holder, holder.leftConnected, holder.rightConnected, item);

            notifyDataSetChanged();
        });


        // Observer برای اتصال راست
        holder.rightConnectionObserver = connected -> {
            Log.d(TAG, " is right connect? " + connected);
            holder.imgRight.setAlpha(connected ? 1.0f : 0.3f);
            holder.rightConnected = connected;
            updateConnectionStatus(holder, holder.leftConnected, holder.rightConnected, item);

            notifyDataSetChanged();
        };
        right.getConnectionStatus().observe(lifecycleOwner, holder.rightConnectionObserver);


        // نمایش سریال ها
        holder.tvLeftSerialNumber.setText(left.getDeviceData().getSerialNumber());
        holder.tvRightSerialNumber.setText(right.getDeviceData().getSerialNumber());
        updateSerialVisibility(item, holder/*, Button snButton*/);

        holder.btnSerialNumber.setOnClickListener(v -> {
            boolean b = item.toggleSerialVisible();
            if (b)
                holder.btnSerialNumber.setIconResource(R.drawable.eye);
            else holder.btnSerialNumber.setIconResource(R.drawable.hide_eye);
            notifyDataSetChanged();
        });
    }

    private void removeObservers(ViewHolder holder) {
        if (holder.item != null) {
            Device left = holder.item.getLeftDevice();
            Device right = holder.item.getRightDevice();

            if (left != null) {
                if (holder.leftBatteryObserver != null) {
                    left.getBatteryLevel().removeObserver(holder.leftBatteryObserver);
                }
                if (holder.leftConnectionObserver != null) {
                    left.getConnectionStatus().removeObserver(holder.leftConnectionObserver);
                }
            }

            if (right != null) {
                if (holder.rightBatteryObserver != null) {
                    right.getBatteryLevel().removeObserver(holder.rightBatteryObserver);
                }
                if (holder.rightConnectionObserver != null) {
                    right.getConnectionStatus().removeObserver(holder.rightConnectionObserver);
                }
            }
        }
    }

    /*@SuppressLint("SetTextI18n")
    private void updateItemStatus(ViewHolder holder, HA_ItemModel item) {

        Device left = item.getLeftDevice();
        Device right = item.getRightDevice();
        AtomicBoolean leftConnection = new AtomicBoolean(false);
        AtomicBoolean rightConnection = new AtomicBoolean(false);

        Log.v("com.pec.cubes.HA.Device", "ok:::: " +left +", " + right);

        // Observe battery and connection
        left.getBatteryLevel().observe(lifecycleOwner, level ->
        {
            int safeLevel = (level != null) ? (int)Math.round(level) : 0;
            holder.leftBattery.setBatteryLevel(safeLevel);
            holder.tvLeftBattery.setText(safeLevel + "%");
        });
        right.getBatteryLevel().observe(lifecycleOwner, level ->
        {
            int safeLevel = (level != null) ? (int)Math.round(level) : 0;
            holder.rightBattery.setBatteryLevel(safeLevel);
            holder.tvRightBattery.setText(safeLevel + "%");
        });

        left.getConnectionStatus().observe(lifecycleOwner, connected -> {
            holder.imgLeft.setAlpha(connected ? 1.0f : 0.3f);
            Log.d(TAG, "left on the conn: " + connected);
            leftConnection.set(connected);
        });
        right.getConnectionStatus().observe(lifecycleOwner, connected -> {
            holder.imgRight.setAlpha(connected ? 1.0f : 0.3f);
            Log.d(TAG, "right on the conn: " + connected);
            rightConnection.set(connected);
        });
        updateConnectionStatus(holder, leftConnection.get(), rightConnection.get());

        // تنظیم وضعیت فعال/غیرفعال
//        if (item.isActive()) {
            holder.itemLayout.setBackgroundResource(R.drawable.round_fill_color_ha_list);
            holder.tvStatus.setTextColor(context.getResources().getColor(R.color.white));
            holder.itemLayout.getBackground().setAlpha(255); // کاملاً مشخص
//        } else {
//            holder.itemLayout.setBackgroundResource(R.drawable.round_fill_color_ha_list);
//            holder.itemLayout.getBackground().setAlpha(150); // نیمه شفاف
//            holder.tvStatus.setTextColor(context.getResources().getColor(R.color.grey_font));
//        }

        // نمایش سریال ها
        holder.tvLeftSerialNumber.setText(left.getDeviceData().getSerialNumber());
        holder.tvRightSerialNumber.setText(right.getDeviceData().getSerialNumber());
        updateSerialVisibility(item, holder);

        holder.btnSerialNumber.setOnClickListener(v -> {
            boolean b = item.toggleSerialVisible();
            if (b)
                holder.btnSerialNumber.setIconResource(R.drawable.hide_eye);
            else holder.btnSerialNumber.setIconResource(R.drawable.eye);
            notifyDataSetChanged();
        });
    }*/

    private void updateConnectionStatus(ViewHolder holder, boolean leftConnection, boolean rightConnection, HA_ItemModel currentItem) {

        if (leftConnection && rightConnection) {
            holder.tvStatus.setText("Both Connected");
            currentItem.setConnected(true);
        } else if (leftConnection) {
            holder.tvStatus.setText("Left Connected");
            currentItem.setConnected(true);
        } else if (rightConnection) {
            holder.tvStatus.setText("Right Connected");
            currentItem.setConnected(true);
        } else {
            holder.tvStatus.setText("Disconnected");
            currentItem.setConnected(false);
        }
    }

    private void updateSerialVisibility(HA_ItemModel item, ViewHolder holder/*, Button snButton*/) {
        holder.tvLeftSerialNumber.setVisibility(item.isSerialVisible() ? VISIBLE : View.GONE);
        holder.tvRightSerialNumber.setVisibility(item.isSerialVisible() ? VISIBLE : View.GONE);
    }


    // This method would actually fetch serial numbers from the device
    /*private void fetchSerialNumbers(HA_ItemModel item) {
        Device device = item.getDevice();
        if (device != null) {
            // Here you'd implement the actual logic to read from the device
            // This is a simplified example
            if (item.isLeftConnected()) {
                // For demonstration purposes, we'll generate a serial number
                // In a real application, you would read this from the device
                item.setLeftSerialNumber(generateSerialNumber());
            }

            if (item.isRightConnected()) {
                item.setRightSerialNumber(generateSerialNumber());
            }
        }
    }*/


    static class ViewHolder {

        HA_ItemModel item;
        boolean leftConnected = false;
        boolean rightConnected = false;

        // Observers
        Observer<Double> leftBatteryObserver;
        Observer<Double> rightBatteryObserver;
        Observer<Boolean> leftConnectionObserver;
        Observer<Boolean> rightConnectionObserver;



        LinearLayout itemLayout;
        TextView tvStatus;
        MaterialButton btnSerialNumber;
        TextView tvLeftSerialNumber;
        TextView tvRightSerialNumber;
        BatteryView leftBattery;
        BatteryView rightBattery;
        TextView tvLeftBattery;
        TextView tvRightBattery;
        ImageView imgLeft;
        ImageView imgRight;
    }
}
