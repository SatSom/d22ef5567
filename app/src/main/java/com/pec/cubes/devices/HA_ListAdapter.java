package com.pec.cubes.devices;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.pec.cubes.HA.Device;
import com.pec.cubes.HA.DeviceManager;
import com.pec.cubes.R;

import java.util.List;
import java.util.UUID;

import iam.thevoid.batteryview.BatteryView;

public class HA_ListAdapter extends BaseAdapter implements DeviceManager.DeviceStatusListener {

    private Context context;
    private List<HA_ItemModel> itemList;
    private OnItemClickListener listener;

    // اجرای این متد موقع تغییر وضعیت دستگاه‌ها
    @Override
    public void onDeviceUpdated(Device device) {
//        if (!device.isConnected()) {
//            Toast.makeText(context, device.getName() + " قطع شد!", Toast.LENGTH_SHORT).show();
//        }
        notifyDataSetChanged(); // ساده‌ترین حالت، برای به‌روزرسانی کل لیست
    }

    public interface OnItemClickListener {
        void onItemClick(HA_ItemModel item, int position);
        void onSerialButtonClick(HA_ItemModel item, int position);
    }

    public HA_ListAdapter(Context context, List<HA_ItemModel> haItemList) {
        this.context = context;
        this.itemList = haItemList;

        // ثبت شدن در لیست لیسنرها برای آپدیت شدن هنگام تغییر وضعیت Device
        DeviceManager.getInstance().addStatusListener(this);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    @Override
    public int getCount() {
        return itemList.size();
    }

    @Override
    public Object getItem(int position) {
        return itemList.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;

        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.ha_2device, parent, false);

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
        }

        HA_ItemModel item = itemList.get(position);

        // تنظیم وضعیت آیتم
        updateItemStatus(holder, item);

        // کلیک روی آیتم
        holder.itemLayout.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(item, position);
            }
        });

        // کلیک روی دکمه سریال
        holder.btnSerialNumber.setOnClickListener(v -> {
            if (listener != null) {
                listener.onSerialButtonClick(item, position);
            }
        });

        return convertView;
    }

    @SuppressLint("SetTextI18n")
    private void updateItemStatus(ViewHolder holder, HA_ItemModel item) {
        // تنظیم وضعیت متن آیتم
        // تنظیم وضعیت متن آیتم براساس اتصال
        updateConnectionStatus(item, holder);

        // تنظیم آلفای تصاویر بر اساس وضعیت اتصال
        // تنظیم آلفای تصاویر بر اساس Central و Peripheral
        holder.imgLeft.setAlpha(item.isLeftConnected() ? 1.0f : 0.5f);
        holder.imgRight.setAlpha(item.isRightConnected() ? 1.0f : 0.5f);

        // تنظیم وضعیت فعال/غیرفعال
        if (item.isActive()) {
            holder.itemLayout.setBackgroundResource(R.drawable.round_fill_color_ha_list);
            holder.tvStatus.setTextColor(context.getResources().getColor(R.color.white));
            holder.itemLayout.getBackground().setAlpha(255); // کاملاً مشخص
        } else {
            holder.itemLayout.setBackgroundResource(R.drawable.round_fill_color_ha_list);
            holder.itemLayout.getBackground().setAlpha(150); // نیمه شفاف
            holder.tvStatus.setTextColor(context.getResources().getColor(R.color.grey_font));
        }

        // تنظیم درصد باتری
        holder.leftBattery.setBatteryLevel(item.getLeftBatteryLevel());
        holder.rightBattery.setBatteryLevel(item.getRightBatteryLevel());
        holder.tvLeftBattery.setText(item.getLeftBatteryLevel() + "%");
        holder.tvRightBattery.setText(item.getRightBatteryLevel() + "%");

        // نمایش سریال ها
        holder.tvLeftSerialNumber.setText(item.getLeftSerial());
        holder.tvRightSerialNumber.setText(item.getRightSerial());
        updateSerialVisibility(item, holder/*, Button snButton*/);
    }

    private void updateConnectionStatus(HA_ItemModel item, ViewHolder holder) {

        if (item.isConnected()) {
            if (item.isLeftConnected() && item.isRightConnected()) {
                holder.tvStatus.setText("Both Connected");
            } else if (item.isLeftConnected()) {
                holder.tvStatus.setText("Left Connected");
            } else if (item.isRightConnected()) {
                holder.tvStatus.setText("Right Connected");
            } else {
                holder.tvStatus.setText("Connected");
            }
        } else {
            holder.tvStatus.setText("Disconnected");
        }
    }

    private void updateSerialVisibility(HA_ItemModel item, ViewHolder holder/*, Button snButton*/) {
        if (item.isSerialVisible()) {
            // Show serial numbers
//            fetchSerialNumbers(item);
            holder.tvLeftSerialNumber.setText(item.getLeftSerial());
            holder.tvRightSerialNumber.setText(item.getRightSerial());
//            snButton.setIcon(context.getDrawable(R.drawable.show_eye)); // Change to your visible eye icon
        } else {
            // Hide serial numbers
            holder.tvLeftSerialNumber.setText(" ");
            holder.tvRightSerialNumber.setText(" ");
//            snButton.setIcon(context.getDrawable(R.drawable.hide_eye));
        }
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

    private String generateSerialNumber() {
        return UUID.randomUUID().toString().substring(0, 10);
    }


    static class ViewHolder {
        LinearLayout itemLayout;
        TextView tvStatus;
        Button btnSerialNumber;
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
