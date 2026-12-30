package com.sam.mukarrar;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

/** Runs a scan of the picked location in the foreground, next to the internal scan. */
public class TreeScanService extends Service {
    public static final String ACTION_PROGRESS = "com.sam.mukarrar.TREE_PROGRESS";
    public static final String ACTION_DONE = "com.sam.mukarrar.TREE_DONE";
    public static final String ACTION_ERROR = "com.sam.mukarrar.TREE_ERROR";
    public static final String EXTRA_CANCEL = "cancel";
    public static final String EXTRA_TREE = "treeUri";
    public static final String EXTRA_LABEL = "treeLabel";

    private static TreeScanner engine;
    public static volatile boolean running = false;

    private Handler ui;
    private PowerManager.WakeLock wakeLock;

    public static void cancel() {
        TreeScanner scanner = engine;
        if (scanner != null) {
            scanner.cancelled = true;
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        this.ui = new Handler(Looper.getMainLooper());
        ((NotificationManager) getSystemService(NotificationManager.class))
                .createNotificationChannel(new NotificationChannel("tree_scan", "فحص مكان مختار", 2));
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && intent.getBooleanExtra(EXTRA_CANCEL, false)) {
            cancel();
            return START_NOT_STICKY;
        }
        if (running) {
            return START_NOT_STICKY;
        }
        String tree = intent != null ? intent.getStringExtra(EXTRA_TREE) : null;
        if (tree == null) {
            return START_NOT_STICKY;
        }
        running = true;
        final String treeUri = tree;
        final String label = intent.getStringExtra(EXTRA_LABEL);
        final long minSize = intent.getLongExtra("minSize", 1L);
        String[] exts = intent.getStringArrayExtra("exts");
        final HashSet<String> extSet = exts != null ? new HashSet<>(Arrays.asList(exts)) : null;
        PowerManager.WakeLock lock = ((PowerManager) getSystemService("power")).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "mukarrar:tree");
        this.wakeLock = lock;
        lock.acquire(21600000L);
        startForeground(2, buildNotif("بيبدأ فحص المكان المختار…"));
        new Thread(new Runnable() {
            @Override
            public void run() {
                runScan(treeUri, label, extSet, minSize);
            }
        }, "tree-scan").start();
        return START_NOT_STICKY;
    }

    private void runScan(String treeUri, final String label, HashSet<String> exts, long minSize) {
        final SafTreeSource source = new SafTreeSource(this, Uri.parse(treeUri));
        TreeScanner scanner = new TreeScanner(source, exts, minSize);
        engine = scanner;
        scanner.scan(treeUri, new TreeScanner.Listener() {
            @Override
            public void onProgress(String phase, String detail, long files, long bytes, int hashed) {
                send(ACTION_PROGRESS, phase, detail, files, bytes);
                notifyProgress(phase + " — " + files + " ملف");
            }

            @Override
            public void onDone(List<TreeGroup> groups, long files, long bytes, int unreadable) {
                try {
                    TreeResults.save(TreeScanService.this, treeUri, label, groups);
                } catch (Exception ignored) {
                }
                Intent intent = new Intent(ACTION_DONE);
                intent.setPackage(getPackageName());
                intent.putExtra("filesScanned", files);
                intent.putExtra("bytesScanned", bytes);
                intent.putExtra("groups", groups.size());
                intent.putExtra("unreadable", unreadable);
                sendBroadcast(intent);
                finishSelf();
            }

            @Override
            public void onError(String message) {
                Intent intent = new Intent(ACTION_ERROR);
                intent.setPackage(getPackageName());
                intent.putExtra("msg", message);
                sendBroadcast(intent);
                finishSelf();
            }
        });
    }

    private void send(String action, String phase, String detail, long files, long bytes) {
        Intent intent = new Intent(action);
        intent.setPackage(getPackageName());
        intent.putExtra("phase", phase);
        intent.putExtra("detail", detail);
        intent.putExtra("filesScanned", files);
        intent.putExtra("bytesScanned", bytes);
        sendBroadcast(intent);
    }

    private Notification buildNotif(String text) {
        return new Notification.Builder(this, "tree_scan")
                .setContentTitle("مكرّر بيفحص المكان المختار")
                .setContentText(text)
                .setSmallIcon(android.R.drawable.stat_notify_sync)
                .setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, LocationActivity.class), 67108864))
                .setOngoing(true)
                .build();
    }

    private void notifyProgress(String text) {
        try {
            ((NotificationManager) getSystemService(NotificationManager.class)).notify(2, buildNotif(text));
        } catch (Throwable ignored) {
        }
    }

    private void finishSelf() {
        running = false;
        PowerManager.WakeLock lock = this.wakeLock;
        if (lock != null && lock.isHeld()) {
            lock.release();
        }
        stopForeground(true);
        stopSelf();
    }

    @Override
    public void onDestroy() {
        running = false;
        PowerManager.WakeLock lock = this.wakeLock;
        if (lock != null && lock.isHeld()) {
            lock.release();
        }
        super.onDestroy();
    }
}
