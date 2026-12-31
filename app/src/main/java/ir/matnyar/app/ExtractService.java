package ir.matnyar.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import ir.matnyar.app.core.Fetcher;
import ir.matnyar.app.core.PageParser;
import ir.matnyar.app.core.Profile;

/** استخراج در پس‌زمینه؛ با خاموش‌شدن صفحه هم ادامه می‌یابد. */
public class ExtractService extends Service {
    static volatile long running = 0;
    static volatile String message = "";
    private volatile boolean stop;
    private Thread worker;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || "stop".equals(intent.getAction())) {
            stop = true;
            if (worker == null) stopSelf();
            return START_NOT_STICKY;
        }
        long id = intent.getLongExtra("id", 0);
        Notification n = note("در حال استخراج…");
        if (Build.VERSION.SDK_INT >= 29) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        else startForeground(1, n);
        if (worker == null) {
            stop = false;
            running = id;
            message = "";
            worker = new Thread(() -> run(id));
            worker.start();
        }
        return START_NOT_STICKY;
    }

    private void run(long id) {
        PowerManager.WakeLock lock = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "matnyar:extract");
        lock.acquire(6 * 60 * 60 * 1000L);
        try {
            Db db = Db.get(this);
            Profile p = db.profile(id);
            int errors = 0, num;
            while (!stop && p != null && (num = db.next(id)) >= 0) {
                try {
                    db.save(id, num, PageParser.parse(Fetcher.get(p.url(num)), p.selector, num));
                    errors = 0;
                } catch (Exception e) {
                    db.fail(id, num, String.valueOf(e.getMessage()));
                    if (++errors >= 5) {
                        message = "پنج خطای پیاپی؛ استخراج متوقف شد. اینترنت و سایت را بررسی کنید.";
                        break;
                    }
                }
                getSystemService(NotificationManager.class).notify(1, note("صفحهٔ " + num));
                Thread.sleep(1500);
            }
        } catch (InterruptedException ignored) {
        } finally {
            if (lock.isHeld()) lock.release();
            running = 0;
            worker = null;
            stopForeground(true);
            stopSelf();
        }
    }

    private Notification note(String text) {
        NotificationManager m = getSystemService(NotificationManager.class);
        m.createNotificationChannel(new NotificationChannel("x", "استخراج", NotificationManager.IMPORTANCE_LOW));
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, "x").setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentTitle("متن‌یار").setContentText(text).setContentIntent(open).setOnlyAlertOnce(true).setOngoing(true).build();
    }

    @Override public void onTimeout(int startId) { stop = true; stopSelf(); }
}
