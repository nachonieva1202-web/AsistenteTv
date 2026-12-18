package com.asistentetv.celu;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

/** Mantiene la conexion con la TV aunque la app este cerrada. */
public class HidService extends Service implements HidController.Listener {

    private static final String CHANNEL = "conexion";
    private static final int ID = 1;

    private HidController hid;
    private boolean foreground;

    static void start(Context c) { c.startForegroundService(new Intent(c, HidService.class)); }

    static void stop(Context c) { c.stopService(new Intent(c, HidService.class)); }

    @Override public void onCreate() {
        super.onCreate();
        NotificationChannel channel = new NotificationChannel(CHANNEL, "Conexi\u00F3n con la TV",
                NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(channel);
        hid = HidController.get(this);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(ID, notification(hid.statusText()),
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE);
            } else {
                startForeground(ID, notification(hid.statusText()));
            }
        } catch (RuntimeException e) { // falta un permiso o Android no lo permite ahora
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!new Prefs(this).wanted()) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!foreground) {
            foreground = true;
            hid.addListener(this);
        }
        hid.start();
        hid.keepAlive();
        return START_STICKY;
    }

    @Override public void onStatus(String text, boolean connected) {
        getSystemService(NotificationManager.class).notify(ID, notification(text));
    }

    private Notification notification(String text) {
        PendingIntent open = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_notif)
                .setContentTitle("Asistente TV")
                .setContentText(text)
                .setContentIntent(open)
                .setOngoing(true)
                .build();
    }

    @Override public void onDestroy() {
        hid.removeListener(this);
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
