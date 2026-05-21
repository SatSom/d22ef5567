package com.pec.cubes.HA;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.pec.cubes.MainActivity;
import com.pec.cubes.R;

/**
 * Foreground service whose only job is to keep the SDK adaptors alive across
 * the Activity / process boundary. {@link DeviceManager} is a singleton, but
 * static state alone is not enough on modern Android - once every component
 * of the app process is gone, the OS reclaims the process and the SDK's
 * {@code CommunicationAdaptor} instances + their underlying
 * {@code BluetoothGatt} links are torn down. Next launch then has to pay the
 * full ~7 s GATT handshake again for the side the BLE controller serialises
 * second.
 *
 * Holding a foreground service keeps the process alive, which keeps the
 * singletons alive, which keeps the adaptors alive. The price is a single
 * IMPORTANCE_MIN notification row in the shade for the duration the service
 * runs - non-dismissible, but silent and unobtrusive.
 *
 * Service is declared with foregroundServiceType="connectedDevice" so
 * Android 14+ allows it to hold BLE in the background.
 */
public class BleSyncService extends Service {

    private static final String TAG = "BleSyncService";

    private static final String CHANNEL_ID = "cube_ble_sync";
    private static final int NOTIFICATION_ID = 1001;

    /** Small delay after BT comes back ON before we kick reconnectAllSaved.
     *  Lets the OS bring its own ACL link up so adaptor.connect() doesn't
     *  race a still-down stack. */
    private static final long BT_ON_RECONNECT_DELAY_MS = 1500L;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    /**
     * Listens for two events that signal "links are back, kick the SDK":
     *   - BluetoothAdapter.ACTION_STATE_CHANGED -> STATE_ON: user toggled
     *     Bluetooth off then on. Our SDK adaptors stayed in Java memory but
     *     their underlying GATT links were torn down by the OS; we need to
     *     redo adaptor.connect() now so the next app open isn't waiting on
     *     a fresh ~7 s GATT discovery.
     *   - BluetoothDevice.ACTION_ACL_CONNECTED for a saved MAC: the aid was
     *     power-cycled (or returned to range) and the OS just re-established
     *     the ACL link. Chase it immediately with our SDK reconnect for
     *     that specific Device.
     */
    private final BroadcastReceiver btReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context ctx, Intent intent) {
            String action = intent.getAction();
            if (action == null) return;
            if (BluetoothAdapter.ACTION_STATE_CHANGED.equals(action)) {
                int state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE,
                        BluetoothAdapter.ERROR);
                Log.d(TAG, "BT state change: " + state);
                if (state == BluetoothAdapter.STATE_ON) {
                    // De-dupe any pending reconnect kick before posting a new one.
                    mainHandler.removeCallbacksAndMessages(BT_RECONNECT_TOKEN);
                    mainHandler.postAtTime(
                            () -> DeviceManager.getInstance().reconnectAllSaved(),
                            BT_RECONNECT_TOKEN,
                            android.os.SystemClock.uptimeMillis() + BT_ON_RECONNECT_DELAY_MS);
                }
            } else if (BluetoothDevice.ACTION_ACL_CONNECTED.equals(action)) {
                BluetoothDevice d = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                if (d != null && d.getAddress() != null) {
                    Log.d(TAG, "ACL_CONNECTED " + d.getAddress());
                    DeviceManager.getInstance().reconnectIfSaved(d.getAddress());
                }
            }
        }
    };

    private final Object BT_RECONNECT_TOKEN = new Object();

    @Override
    public void onCreate() {
        super.onCreate();
        Log.i(TAG, "onCreate");
        createNotificationChannel();
        registerBtReceiver();
    }

    private void registerBtReceiver() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        filter.addAction(BluetoothDevice.ACTION_ACL_CONNECTED);
        // RECEIVER_NOT_EXPORTED: we only care about system-sourced broadcasts.
        // Required form on Android 14+, harmless on older.
        ContextCompat.registerReceiver(this, btReceiver, filter,
                ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.i(TAG, "onStartCommand flags=" + flags + " startId=" + startId);
        // Promote to foreground immediately. Android kills any service that
        // takes longer than ~5 s to call startForeground() after start.
        startForeground(NOTIFICATION_ID, buildNotification());

        // First-time init is idempotent (firstTimeInitDone flag inside
        // DeviceManager) so it is safe to call here even if SplashActivity
        // already did. Warm-init kicks the SDK adaptor.connect() chain on a
        // background thread; we don't block on it.
        DeviceManager.getInstance().firstTimeInitialisation(getApplicationContext());
        DeviceManager.getInstance().warmInitSavedPair(getApplicationContext());

        // START_STICKY so Android restarts us if the process is killed while
        // the service is running. The next onStartCommand will receive a null
        // Intent which is fine - all we need is to re-hold the foreground
        // notification and re-trigger warm-init.
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        // Not a bound service.
        return null;
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        // User swiped the app from recents. We deliberately do NOT stop:
        // the whole point of this service is to outlive the Activity so the
        // SDK adaptors stay warm. Just log and continue.
        Log.i(TAG, "onTaskRemoved (user swiped from recents) - service continues");
        super.onTaskRemoved(rootIntent);
    }

    @Override
    public void onDestroy() {
        Log.i(TAG, "onDestroy");
        mainHandler.removeCallbacksAndMessages(BT_RECONNECT_TOKEN);
        try { unregisterReceiver(btReceiver); } catch (IllegalArgumentException ignored) {}
        super.onDestroy();
    }

    /**
     * Creates the notification channel used by the foreground notification.
     * IMPORTANCE_MIN: no sound, no popup, no lockscreen, just a quiet row at
     * the bottom of the notification shade. Idempotent - safe to call every
     * onCreate.
     */
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(
                CHANNEL_ID,
                getString(R.string.app_name),
                NotificationManager.IMPORTANCE_MIN);
        ch.setDescription("Keeps the hearing aid connection alive in the background.");
        ch.setShowBadge(false);
        nm.createNotificationChannel(ch);
    }

    private Notification buildNotification() {
        // Tap the notification to bring MainActivity to the foreground.
        Intent open = new Intent(this, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = android.app.PendingIntent.FLAG_UPDATE_CURRENT
                | android.app.PendingIntent.FLAG_IMMUTABLE;
        android.app.PendingIntent contentIntent =
                android.app.PendingIntent.getActivity(this, 0, open, flags);

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(getString(R.string.app_name))
                .setContentText("Ready")
                .setOngoing(true)
                .setShowWhen(false)
                .setOnlyAlertOnce(true)
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setVisibility(NotificationCompat.VISIBILITY_SECRET)
                .setContentIntent(contentIntent)
                .build();
    }

    /**
     * Helper for callers that want to start (or no-op re-start) the service.
     * Uses startForegroundService on API 26+ so the system gives the service
     * a short grace window to call startForeground().
     */
    public static void start(Context context) {
        Intent i = new Intent(context, BleSyncService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(i);
        } else {
            context.startService(i);
        }
    }
}
