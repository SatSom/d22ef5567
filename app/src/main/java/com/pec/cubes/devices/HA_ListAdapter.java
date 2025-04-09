package com.pec.cubes.devices;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.pec.cubes.R;

import java.util.List;
import java.util.Random;

public class HA_ListAdapter extends BaseAdapter {

    private Context context;
    private List<HA_ItemModel> itemList;

    public HA_ListAdapter(Context context, List<HA_ItemModel> haItemList) {
        this.context = context;
        this.itemList = haItemList;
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
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.ha_2device, parent, false);
        }

        HA_ItemModel item = itemList.get(position);

        TextView tvStatus = convertView.findViewById(R.id.status_tv);
        Button btnSerialNumber = convertView.findViewById(R.id.sn_btn);
        TextView tvLeftSerialNumber = convertView.findViewById(R.id.serialNumberLeft_tv);
        LinearLayout itemLayout = convertView.findViewById(R.id.root_haItem);

        // تنظیم وضعیت متن آیتم
        tvStatus.setText(item.isActive() ? "Activate" : "Disable");

        // کلیک روی `LinearLayout` برای فعال/غیرفعال کردن آیتم‌ها
        itemLayout.setOnClickListener(v -> {
            for (HA_ItemModel i : itemList) {
                i.setActive(false);  // غیرفعال کردن همه آیتم‌ها
            }
            item.setActive(true);  // فعال کردن آیتم کلیک‌شده
            notifyDataSetChanged(); // به‌روزرسانی لیست
        });

        // کلیک روی دکمه برای تولید عدد تصادفی ۱۰ رقمی
        btnSerialNumber.setOnClickListener(v -> {
            String randomNum = generateRandomNumber();
            item.setRandomNumber(randomNum);
            tvLeftSerialNumber.setText(randomNum);
        });

        return convertView;
    }

    // تابع تولید عدد ۱۰ رقمی تصادفی
    private String generateRandomNumber() {
        Random random = new Random();
        StringBuilder number = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            number.append(random.nextInt(10)); // تولید عدد بین 0 تا 9
        }
        return number.toString();
    }
}
