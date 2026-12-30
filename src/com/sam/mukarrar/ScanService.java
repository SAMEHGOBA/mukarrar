package com.sam.mukarrar;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import com.sam.mukarrar.Models;
import com.sam.mukarrar.ScanEngine;
import java.io.File;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

/* loaded from: classes.dex */
public class ScanService extends Service {
    public static final String ACTION_DONE = "com.sam.mukarrar.DONE";
    public static final String ACTION_ERROR = "com.sam.mukarrar.ERROR";
    public static final String ACTION_PROGRESS = "com.sam.mukarrar.PROGRESS";
    public static final String EXTRA_CANCEL = "cancel";
    private static ScanEngine engine;
    public static volatile boolean running = false;
    private Handler ui;
    private PowerManager.WakeLock wakeLock;

    public static void cancel() {
        ScanEngine scanEngine = engine;
        if (scanEngine != null) {
            scanEngine.cancelled = true;
        }
    }

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override // android.app.Service
    public void onCreate() {
        super.onCreate();
        this.ui = new Handler(Looper.getMainLooper());
        ((NotificationManager) getSystemService(NotificationManager.class)).createNotificationChannel(new NotificationChannel("scan", "فحص الملفات", 2));
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        if (intent != null && intent.getBooleanExtra(EXTRA_CANCEL, false)) {
            cancel();
            return 2;
        }
        if (running) {
            return 1;
        }
        running = true;
        final long longExtra = intent != null ? intent.getLongExtra("minSize", 1L) : 1L;
        String[] stringArrayExtra = intent != null ? intent.getStringArrayExtra("exts") : null;
        final HashSet hashSet = stringArrayExtra != null ? new HashSet(Arrays.asList(stringArrayExtra)) : null;
        PowerManager.WakeLock newWakeLock = ((PowerManager) getSystemService("power")).newWakeLock(1, "mukarrar:scan");
        this.wakeLock = newWakeLock;
        newWakeLock.acquire(21600000L);
        startForeground(1, buildNotif("بيبدأ الفحص…"));
        new Thread(new Runnable() { // from class: com.sam.mukarrar.ScanService.1
            @Override // java.lang.Runnable
            public final void run() {
                ScanService.this.lambda$onStartCommand$0(hashSet, longExtra);
            }
        }, "scan").start();
        return 1;
    }

    public void lambda$onStartCommand$0(HashSet hashSet, long j) {
        ScanEngine scanEngine = new ScanEngine();
        engine = scanEngine;
        scanEngine.scan(hashSet, j, new ScanEngine.Listener() { // from class: com.sam.mukarrar.ScanService.2
            @Override // com.sam.mukarrar.ScanEngine.Listener
            public void onProgress(String str, String str2, long j2, long j3, int i) {
                ScanService.this.send(ScanService.ACTION_PROGRESS, str, str2, j2, j3);
                ((NotificationManager) ScanService.this.getSystemService(NotificationManager.class)).notify(1, ScanService.this.buildNotif(str + " — " + j2 + " ملف"));
            }

            @Override // com.sam.mukarrar.ScanEngine.Listener
            public void onDone(List<Models.DupGroup> list, long j2, long j3) {
                try {
                    Models.save(new File(ScanService.this.getFilesDir(), "last_scan.json"), list);
                } catch (Exception e) {
                }
                Intent intent = new Intent(ScanService.ACTION_DONE);
                intent.setPackage(ScanService.this.getPackageName());
                intent.putExtra("filesScanned", j2);
                intent.putExtra("bytesScanned", j3);
                intent.putExtra("groups", list.size());
                ScanService.this.sendBroadcast(intent);
                ScanService.this.finishSelf();
            }

            @Override // com.sam.mukarrar.ScanEngine.Listener
            public void onError(String str) {
                Intent intent = new Intent(ScanService.ACTION_ERROR);
                intent.setPackage(ScanService.this.getPackageName());
                intent.putExtra("msg", str);
                ScanService.this.sendBroadcast(intent);
                ScanService.this.finishSelf();
            }
        });
    }

    public void send(String str, String str2, String str3, long j, long j2) {
        Intent intent = new Intent(str);
        intent.setPackage(getPackageName());
        intent.putExtra("phase", str2);
        intent.putExtra("detail", str3);
        intent.putExtra("filesScanned", j);
        intent.putExtra("bytesScanned", j2);
        sendBroadcast(intent);
    }

    public Notification buildNotif(String str) {
        return new Notification.Builder(this, "scan").setContentTitle("مكرّر بيفحص الجهاز").setContentText(str).setSmallIcon(android.R.drawable.stat_notify_sync).setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, (Class<?>) MainActivity.class), 67108864)).setOngoing(true).build();
    }

    public void finishSelf() {
        running = false;
        PowerManager.WakeLock wakeLock = this.wakeLock;
        if (wakeLock != null && wakeLock.isHeld()) {
            this.wakeLock.release();
        }
        stopForeground(true);
        stopSelf();
    }

    @Override // android.app.Service
    public void onDestroy() {
        running = false;
        PowerManager.WakeLock wakeLock = this.wakeLock;
        if (wakeLock != null && wakeLock.isHeld()) {
            this.wakeLock.release();
        }
        super.onDestroy();
    }
}
