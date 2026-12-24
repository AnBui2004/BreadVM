package hey.bread.vm;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

import androidx.core.app.NotificationCompat;

import com.anbui.elephant.utils.NotificationUtils;
import com.anbui.elephant.utils.usb.UsbKeeper;

import hey.bread.vm.manager.ProcessManager;
import hey.bread.vm.manager.memory.RunManager;

import java.util.Objects;

public class MainService extends Service {
    public static String CHANNEL_ID = "Bread VM Service";
    private final int NOTIFICATION_ID = 1;

    private final String STOP_ACTION = "STOP";

    @Override
    public void onCreate() {
        super.onCreate();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            NotificationUtils.createChannel(getString(R.string.bread_vm_service), getString(R.string.main_service_notification_description), CHANNEL_ID, NotificationManager.IMPORTANCE_LOW, getApplicationContext());

        Intent stopSelf = new Intent(this, MainService.class);
        stopSelf.setAction(STOP_ACTION);
        PendingIntent pStopSelf = PendingIntent.getService(
                this, 0, stopSelf, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
        );

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(getString(R.string.bread_vm_service))
                .setContentText(getText(R.string.vms_are_running))
                .setSmallIcon(R.drawable.bread_vm_24px)
                .addAction(R.drawable.close_24px, getString(R.string.shutdown), pStopSelf)
                .build();

        startForeground(NOTIFICATION_ID, notification);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && Objects.equals(intent.getAction(), STOP_ACTION)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE);
            } else {
                stopForeground(true);
            }
            stopSelf();
            return START_NOT_STICKY;
        }

        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        ProcessManager.killAllQemu(getApplicationContext());
        RunManager.clear();
        UsbKeeper.release();
        super.onDestroy();
    }
}