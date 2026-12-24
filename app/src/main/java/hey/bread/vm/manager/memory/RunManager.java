package hey.bread.vm.manager.memory;

import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.anbui.elephant.dialog.AlertDialog;
import com.anbui.elephant.proot.ProotRunner;
import com.anbui.elephant.utils.usb.UsbKeeper;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import hey.bread.vm.R;
import hey.bread.vm.crashtracker.CrashTrackerUtils;
import hey.bread.vm.logger.BreadStatus;
import hey.bread.vm.main.core.LogAnalyzer;
import hey.bread.vm.main.core.MainStartVM;
import hey.bread.vm.manager.ProcessManager;
import hey.bread.vm.manager.VmServiceManager;
import hey.bread.vm.settings.SettingsData;
import hey.bread.vm.utils.ClipboardUltils;
import hey.bread.vm.utils.TextUtils;

public class RunManager {
    static ConcurrentMap<String, String> vmCommand = new ConcurrentHashMap<>();
    static ConcurrentMap<String, Set<UsbOtgMemoryData>> vmOtg = new ConcurrentHashMap<>();

    public static boolean exist(String vmId) {
        return vmCommand.get(vmId) != null;
    }

    public static void addCommand(String vmId, String command) {
        vmCommand.put(vmId, command);
    }

    public static String getCommand(String vmId) {
        return vmCommand.get(vmId) == null ? "" : vmCommand.get(vmId);
    }

    public static void addOtg(String vmId, String name, String id) {
        Set<UsbOtgMemoryData> usbOtgMemoryDataSet = vmOtg.get(vmId);
        if (usbOtgMemoryDataSet == null)
            usbOtgMemoryDataSet = new HashSet<>();
        UsbOtgMemoryData usbOtgMemoryData = new UsbOtgMemoryData();
        usbOtgMemoryData.name = name;
        usbOtgMemoryData.id = id;
        usbOtgMemoryDataSet.add(usbOtgMemoryData);
        vmOtg.put(vmId, usbOtgMemoryDataSet);
    }

    public static Set<UsbOtgMemoryData> getOtg(String vmId) {
        return vmOtg.get(vmId);
    }

    public static void removeOtgDevice(String vmId, String deviceId) {
        Set<UsbOtgMemoryData> usbOtgMemoryDataSet = vmOtg.get(vmId);
        if (usbOtgMemoryDataSet == null) return;
        Set<UsbOtgMemoryData> newUsbOtgMemoryDataSet = new HashSet<>();
        for (UsbOtgMemoryData data : usbOtgMemoryDataSet) {
            if (!data.id.equals(deviceId)) {
                newUsbOtgMemoryDataSet.add(data);
            }
        }
        vmOtg.put(vmId, newUsbOtgMemoryDataSet);
    }

    public static void removeOtg(String vmId) {
        vmOtg.remove(vmId);
    }

    public static void remove(String vmId) {
        vmCommand.remove(vmId);
        vmOtg.remove(vmId);
    }

    public static void clear() {
        vmCommand.clear();
        vmOtg.clear();
    }

    public static void runVm(String vmId, String vmName, String command, Context context) {
        addCommand(vmId, command);

        ProotRunner prootRunner = new ProotRunner(context);
        prootRunner.setDefaultShellBash();
        prootRunner.setStartup("export XDG_RUNTIME_DIR=/tmp && unset PULSE_SERVER");
        prootRunner.execute(command, new ProotRunner.ProotRunnerCallback() {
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

                remove(vmId);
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

                remove(vmId);
                UsbKeeper.release(vmId);
                if (!ProcessManager.isQemuRunning(context)) VmServiceManager.stopService(context);
            }
        });
    }
}
