package com.pec.cubes.HA;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.pec.cubes.Utils.EventsHadlers.EventReceiver;

import java.lang.reflect.Type;

public class EventReceiverAdapter implements JsonDeserializer<EventReceiver>, JsonSerializer<EventReceiver> {
    @Override
    public EventReceiver deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) {
        return null; // هنگام لود، مقدار null برمی‌گرده (یا می‌تونی دستی دستی‌سازی کنی)
    }

    @Override
    public JsonElement serialize(EventReceiver src, Type typeOfSrc, JsonSerializationContext context) {
        return JsonNull.INSTANCE; // ذخیره نمی‌کنیم
    }
}
