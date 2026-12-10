package hey.bread.vm;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.core.app.NotificationCompat;

import com.anbui.elephant.dialog.AlertDialog;
import com.anbui.elephant.utils.usb.UsbKeeper;

import hey.bread.vm.crashtracker.CrashTrackerUtils;
import hey.bread.vm.logger.BreadStatus;
import hey.bread.vm.main.core.LogAnalyzer;
import hey.bread.vm.main.core.MainStartVM;
import hey.bread.vm.manager.ProcessManager;
import hey.bread.vm.manager.VmServiceManager;
import hey.bread.vm.manager.memory.RunManager;
import hey.bread.vm.settings.SettingsData;
import hey.bread.vm.utils.ClipboardUltils;

import com.anbui.elephant.proot.ProotRunner;
import hey.bread.vm.utils.TextUtils;

import java.util.Objects;

public class MainService extends Service {
    public static String CHANNEL_ID = "Bread VM Service";
    private final int NOTIFICATION_ID = 1;
    public static String thisVmId = "";
    public static String vmName = "Bread VM";
    public static String env = null;
    private static String TAG = "MainService";
    public static MainService service;
    public static Context activityContext;

    private final String STOP_ACTION = "STOP";

    @Override
    public void onCreate() {
        super.onCreate();
        service = this;
        createNotificationChannel();

        Intent stopSelf = new Intent(this, MainService.class);
        stopSelf.setAction(STOP_ACTION);
        PendingIntent pStopSelf = PendingIntent.getService(
                this, 0, stopSelf, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
        );

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(getText(R.string.vms_are_running))
                .setSmallIcon(R.drawable.bread_vm_24px)
                .addAction(R.drawable.close_24px, getString(R.string.stop), pStopSelf)
                .build();

        startForeground(NOTIFICATION_ID, notification);

        if (env != null) {
            if (service != null) {
                startCommand(thisVmId, vmName, env, activityContext);
            }
        } else {
            Log.e(TAG, "env is null");
        }
    }

    public static void stopService() {
        new Thread(() -> {
            if (service != null) {
                service.stopForeground(true);
                service.stopSelf();
                ProcessManager.killAllQemu(activityContext);
            }
        }).start();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && Objects.equals(intent.getAction(), STOP_ACTION)) {
            new Thread(() -> {
                ProcessManager.killAllQemu(this);
                RunManager.clear();
                UsbKeeper.release();
                new Handler(Looper.getMainLooper()).post(() -> {
                    stopForeground(true);
                    stopSelf();
                });
            }).start();
        }
        return START_NOT_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_ID, CHANNEL_ID,
                    NotificationManager.IMPORTANCE_LOW
            );

            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(serviceChannel);
        }
    }

    public static void startCommand(String vmId, String vmName, String env, Context context) {
        ProotRunner prootRunner = new ProotRunner(activityContext);
        prootRunner.setDefaultShellBash();
        prootRunner.setStartup("export XDG_RUNTIME_DIR=/tmp && unset PULSE_SERVER");
        prootRunner.execute(env, new ProotRunner.ProotRunnerCallback() {
            @Override
            public void onRunning(String command, String newLine) {
                BreadStatus.logError(TextUtils.redactSecrets(newLine));
            }

            @Override
            public void onFinished(String command, String log, int status) {
                if (context instanceof Activity activity) {
                    if (activity.isFinishing() || activity.isDestroyed()) {
                        return;
                    }
                } else {
                    Log.e(TAG, "context is not an Activity");
                    return;
                }

                if (!(log.trim().isEmpty() || log.trim().equals(MainStartVM.TAG_FINISHED_WITHOUT_ERROR))) {
                    new Handler(Looper.getMainLooper()).post(() -> {
                        MainStartVM.dismissDialog(vmId);

                        if (!LogAnalyzer.isError(vmId, command, log, context)) {
                            if (!SettingsData.alwaysShowLog(context) && status == prootRunner.SUCCESS) return;

                            String finalLog = log.contains(MainStartVM.TAG_FINISHED_WITHOUT_ERROR) ? log.substring(0, log.lastIndexOf(MainStartVM.TAG_FINISHED_WITHOUT_ERROR) - 1) : log;

                            new AlertDialog()
                                    .setIcon(R.drawable.stack_24px)
                                    .setTitle(vmName)
                                    .setMessage(finalLog)
                                    .setOnPositiveButtonClicked(R.string.copy, () -> ClipboardUltils.copyToClipboard(context, log))
                                    .setOnNegativeButtonClicked(R.string.close)
                                    .showDialog(activity);
                        }
                    });
                }

                RunManager.remove(vmId);
                UsbKeeper.release(vmId);
                if (!ProcessManager.isQemuRunning(context)) VmServiceManager.stopService(context);
            }

            @Override
            public void onError(String command, Exception exception) {
                if (context instanceof Activity activity) {
                    if (activity.isFinishing() || activity.isDestroyed()) {
                        return;
                    }
                } else {
                    Log.e(TAG, "context is not an Activity");
                    return;
                }

                new Handler(Looper.getMainLooper()).post(() -> {
                    LogAnalyzer.isStopedWithError = true;
                    MainStartVM.dismissDialog(vmId);

                    if (Objects.requireNonNull(exception.getMessage()).contains("android.content.Context.getFilesDir()")) {
                        CrashTrackerUtils.showCoreFeatureErrorDialog(activity, exception);
                        return;
                    }

                    new AlertDialog()
                            .setIcon(R.drawable.terminal_24px)
                            .setTitle(R.string.something_went_wrong)
                            .setMessage(exception.getMessage())
                            .setOnPositiveButtonClicked(R.string.copy, () -> ClipboardUltils.copyToClipboard(context, exception.getMessage()))
                            .setOnNegativeButtonClicked(R.string.close)
                            .setError(true)
                            .showDialog(activity);
                });

                RunManager.remove(vmId);
                UsbKeeper.release(vmId);
                if (!ProcessManager.isQemuRunning(context)) VmServiceManager.stopService(context);
            }
        });
    }
}