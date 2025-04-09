package com.pec.cubes.Interfaces;

public interface CallBackOperation {

    /**
     * وقتی عملیات خاصی شروع می‌شود (مثلاً تغییر پارامتر) فراخوانی می‌شود.
     */
    void onOperationStarted(String operationName);

    /**
     * وقتی عملیات با موفقیت پایان می‌یابد فراخوانی می‌شود.
     */
    void onOperationFinished(String operationName);

    /**
     * وقتی در هنگام عملیات خطایی رخ دهد (در صورت نیاز).
     */
    void onOperationError(String operationName, String errorMessage);

    /**
     * وقتی کتابخانه باتری را آپدیت کند، این متد فراخوانی می‌شود.
     */
    void onBatteryLevelUpdated(int batteryLevel);

}

