package hey.bread.vm.main.core;

import static android.os.Build.VERSION.SDK_INT;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.anbui.elephant.database.IdManager;
import com.anbui.elephant.dialog.AlertDialog;
import com.anbui.elephant.utils.DeviceUtils;
import com.anbui.elephant.utils.IOFileUtils;
import com.anbui.elephant.utils.NetworkUtils;
import com.anbui.elephant.utils.PackageUtils;
import com.anbui.elephant.utils.ServiceUtils;

import hey.bread.qemu.Config;
import hey.bread.qemu.MainSettingsManager;
import hey.bread.qemu.MainVNCActivity;
import hey.bread.vm.MainService;
import hey.bread.vm.R;
import hey.bread.vm.manager.param.ParamGenerator;
import hey.bread.vm.crashtracker.CrashTrackerUtils;
import hey.bread.vm.logger.BreadStatus;
import com.anbui.elephant.database.bread.DataItem;
import hey.bread.vm.manager.FreezeManager;
import hey.bread.vm.manager.param.ParamManager;
import hey.bread.vm.manager.UniversalActions;
import hey.bread.vm.manager.qmp.QmpSender;
import hey.bread.vm.manager.SafetyManager;
import hey.bread.vm.manager.VmFileManager;
import hey.bread.vm.manager.VmAudioManager;
import hey.bread.vm.manager.VmServiceManager;
import hey.bread.vm.manager.memory.RunManager;
import hey.bread.vm.settings.ExternalVNCSettingsActivity;
import hey.bread.vm.utils.DialogUtils;
import hey.bread.vm.utils.FileUtils;
import hey.bread.vm.utils.PermissionUtils;
import hey.bread.vm.utils.TextUtils;

import java.io.File;

public class MainStartVM {
    public static final String TAG = "HomeStartVM";
    public static final String TAG_FINISHED_WITHOUT_ERROR = "This VM has shut down.";
    public static boolean skipIDEwithARM64DialogInStartVM = false;
    public static boolean breakNow = false;
    public static final Handler handlerForLaunch = new Handler(Looper.getMainLooper());
    public static Runnable tickForLaunch = null;

    public static boolean forceDisableMigrate = false;
    public static String lastVMName = "";
    public static String lastEnv = "";
    public static String lastVMID = "";
    public static String lastThumbnailFile = "";
    public static String pendingVMName = "";
    public static String pendingEnv = "";
    public static String pendingVMID = "";
    public static String pendingThumbnailFile = "";
    public static boolean isLaunchFromPending = false;
    public static String runCommandFormat = "%s";

    private static StartVmDialog dialog;

    public static final int PENDDING_EMPTY = -1;

    public static final int STARTED_VM = 0;
    public static final int STARTED_VM_READY_RUNNING = 1;

    public static final int ERROR_VM = 10;
    public static final int ERROR_BREAK = 11;
    public static final int ERROR_INVALID_VM_ID = 12;
    public static final int ERROR_MAKE_TEMP_FOLDER = 13;
    public static final int ERROR_UNSAFE_COMMAND = 14;
    public static final int ERROR_ACCEL = 15;
    public static final int ERROR_VNC_TCP_PORT = 16;
    public static final int ERROR_SHARED_FOLDER = 17;
    public static final int ERROR_RESUME = 18;

    public interface MainStartVMCallback {
        void onStarted(int statusCode, String message);

        void onError(int errorCode, String message);
    }

    public static void startNow(Activity activity, DataItem vmConfig) {
        breakNow = false;

        Config.vmID = vmConfig.getId();

        UniversalActions.setArch(vmConfig.getArch(), activity);

        new Thread(() -> {
            if (!RunManager.exist(vmConfig.getId())) {
                activity.runOnUiThread(() -> {
                    if (
                            MainSettingsManager.getVmUi(activity).equals("VNC") ||
                                    (MainSettingsManager.getVmUi(activity).equals("X11") && !DisplaySystem.isUseBuiltInX11())
                    ) {
                        showDialog(activity, vmConfig.getId(), vmConfig.getName(), vmConfig.getThumbnail(), activity.getString(R.string.preparing));
                    }
                });

                try {
                    VmFileManager.removeTemp(activity, vmConfig.getId());
                } catch (SecurityException e) {
                    LogAnalyzer.isStopedWithError = true;

                    if (
                            !activity.isFinishing() && !activity.isDestroyed()
                    )
                        activity.runOnUiThread(() -> CrashTrackerUtils.showCoreFeatureErrorDialog(activity, e));
                    return;
                }
            }

            String env = ParamGenerator.env(activity, vmConfig);
            activity.runOnUiThread(() -> startNow(activity, vmConfig.getName(), env, vmConfig.getId(), vmConfig.getThumbnail(), dialog));
        }).start();
    }

    public static void startNow(
            Context context,
            String vmName,
            String env,
            String vmID,
            String thumbnailFile,
            StartVmDialog dialog
    ) {
        startNow(context, vmName, env, vmID, thumbnailFile, dialog, null);
    }

    public static void startNow(
            Context context,
            String vmName,
            String env,
            String vmID,
            String thumbnailFile,
            StartVmDialog dialog,
            MainStartVMCallback callback
    ) {
        new Thread(() -> {
            while (!breakNow && VmServiceManager.isKillingService) {
                try {
                    // Wait for all Qemu processes to be terminated, using the delay preset in VMManager.killallqemuprocesses.
                    Thread.sleep(3000);
                } catch (InterruptedException ignored) {}
            }

            new Handler(Looper.getMainLooper()).post(() -> initToStartVm(context, vmName, env, vmID, thumbnailFile, dialog, callback));
        }).start();
    }

    public static void initToStartVm(
            Context context,
            String vmName,
            String env,
            String vmID,
            String thumbnailFile,
            StartVmDialog dialog,
            MainStartVMCallback callback
    ) {
        if (context instanceof Activity activity) {
            if (!PermissionUtils.storagepermission(activity, true)) breakNow = true;
            if (!PermissionUtils.postNotificationPermission(activity, true)) breakNow = true;
        }

        if (breakNow) {
            breakNow = false;
            dismissDialog();
            if (callback != null) callback.onError(PENDDING_EMPTY, "");
            return;
        }

        // Do not reset when continuing to run on the built-in X11 screen.
        if (!isLaunchFromPending) setDefault();

        if (isLaunchFromPending) {
            isLaunchFromPending = false;
            if (!IdManager.isValid(pendingVMID)) {
                if (callback != null) callback.onError(ERROR_INVALID_VM_ID, "");
                return;
            }
            pendingVMID = "";
        } else {
            if (MainSettingsManager.getVmUi(context).equals("X11") && !DisplaySystem.isUseBuiltInX11()) {
                if (!PackageUtils.installed(context, "com.termux.x11")) {
                    DialogUtils.needInstallTermuxX11(context);
                    return;
                }
            }

            lastVMName = vmName;
            lastEnv = env;
            lastVMID = vmID;
            lastThumbnailFile = thumbnailFile;

            if (MainSettingsManager.getVmUi(context).equals("X11") && !RunManager.exist(vmID)) {
                if (MainSettingsManager.getRunQemuWithXterm(context)) {
                    String logFilePath = VmFileManager.getLog(context, vmID);
                    runCommandFormat = String.format(runCommandFormat, "mkdir -p \"" + new File(logFilePath).getParent() + "\"; xterm -e bash -c \"%s 2>&1 | tee " + logFilePath + "\"; cat " + logFilePath + "; rm " + logFilePath);
                } else {
                    runCommandFormat = String.format(runCommandFormat, "bash -c \"%s\"");
                }

                if (DisplaySystem.isUseBuiltInX11()) {
                    pendingVMName = vmName;
                    pendingEnv = env;
                    pendingVMID = vmID;
                    pendingThumbnailFile = thumbnailFile;
                    DisplaySystem.launch(context);
                    return;
                }
            }
        }

        breakNow = false;

        // It is unlikely that this will happen.
        if (!IdManager.isValid(vmID)) {
            if (callback != null) callback.onError(ERROR_INVALID_VM_ID, "");
            return;
        }

        Config.vmID = vmID;

        if (RunManager.exist(vmID)) {
            dismissDialog();
            DisplaySystem.launch(context);
            if (
                    !MainSettingsManager.getVmUi(context).equals("VNC") &&
                            !DisplaySystem.isUseBuiltInX11()
            )
                VmAudioManager.stream(vmID);

            if (callback != null) callback.onStarted(STARTED_VM_READY_RUNNING, "");
            return;
        }

        // Place it here to avoid freezing when the dialog box appears upon returning to the virtual machine.
        if (dialog == null || !dialog.isShowing())
            showDialog((Activity) context, vmID, vmName, thumbnailFile, null);

        File romDir = new File(Config.getCacheDir() + "/" + vmID);
        if (!romDir.exists()) {
            if (!romDir.mkdirs()) {
                DialogUtils.oopsDialog(context, context.getString(R.string.vm_cache_dir_failed_to_create_content));

                dismissDialog();
                if (callback != null) callback.onError(ERROR_MAKE_TEMP_FOLDER, "");
                return;
            }
        }

        int safetyCode = SafetyManager.checkCommand(env);

        if (safetyCode != SafetyManager.VALID) {
            if (context instanceof Activity activity) {
                new AlertDialog()
                        .setIcon(R.drawable.verified_user_24px)
                        .setTitle(R.string.problem_has_been_detected)
                        .setMessage(context.getString(R.string.harmful_command_was_detected) + " " + context.getResources().getString(R.string.reason) + ": " + SafetyManager.getReason(context, safetyCode))
                        .setOnPositiveButtonClicked(R.string.ok)
                        .showDialog(activity);
            }

            dismissDialog();
            if (callback != null) callback.onError(ERROR_UNSAFE_COMMAND, "");
            return;
        }

        if (!DeviceUtils.is64bit()) {
            if (env.contains("tcg,thread=multi")) {
                StartVmDialog finalDialog1 = dialog;

                if (context instanceof Activity activity) {
                    new AlertDialog()
                            .setIcon(R.drawable.warning_48px)
                            .setTitle(R.string.problem_has_been_detected)
                            .setMessage(R.string.can_not_use_mttcg)
                            .setOnPositiveButtonClicked(R.string.ok, () -> startNow(context, vmName, env.replace("tcg,thread=multi", "tcg,thread=single"), vmID, thumbnailFile, finalDialog1))
                            .setOnNegativeButtonClicked(R.string.cancel)
                            .setError(true)
                            .showDialog(activity);
                }

                dismissDialog();
                if (callback != null) callback.onError(ERROR_ACCEL, "");
                return;
            }
        }

        if (MainSettingsManager.getVncExternal(context) &&
                NetworkUtils.isPortOpen("localhost", 5900 + Config.defaultVNCPort, 500)) {
            if (context instanceof Activity activity) {
                new AlertDialog()
                        .setIcon(R.drawable.warning_48px)
                        .setTitle(R.string.problem_has_been_detected)
                        .setMessage(R.string.the_vnc_server_port_you_set_is_currently_in_use_by_other)
                        .setOnPositiveButtonClicked(R.string.go_to_settings, () -> context.startActivity(new Intent(context, ExternalVNCSettingsActivity.class)))
                        .setOnNegativeButtonClicked(R.string.close)
                        .showDialog(activity);
            }
            dismissDialog();
            if (callback != null) callback.onError(ERROR_VNC_TCP_PORT, "");
            return;
        }

        new Thread(() -> {
            Boolean isExceeded = null;
            Exception exception = null;

            try {
                isExceeded = env.contains(FileUtils.getExternalFilesDirectory(context).getPath() + "/SharedFolder") && IOFileUtils.getSize(FileUtils.getExternalFilesDirectory(context).getPath() + "/SharedFolder") * Math.pow(10, -6) > 516;
            } catch (SecurityException e) {
                exception = e;
            }

            Boolean finalIsExceeded = isExceeded;
            Exception finalException = exception;
            new Handler(Looper.getMainLooper()).post(() -> {
                if (finalIsExceeded == null) {
                    LogAnalyzer.isStopedWithError = true;

                    if (context instanceof Activity activity) {
                        if (!activity.isFinishing() && !activity.isDestroyed())
                            activity.runOnUiThread(() -> CrashTrackerUtils.showCoreFeatureErrorDialog(activity, finalException));
                    }

                    return;
                }

                if (finalIsExceeded) {
                    if (context instanceof Activity activity) {
                        new AlertDialog()
                                .setIcon(R.drawable.warning_48px)
                                .setTitle(R.string.problem_has_been_detected)
                                .setMessage(R.string.shared_folder_is_too_large_content)
                                .setOnPositiveButtonClicked(R.string.open_shared_folder, () -> FileUtils.openFolder(context, FileUtils.getExternalFilesDirectory(context).getPath() + "/SharedFolder"))
                                .setOnNegativeButtonClicked(R.string.close)
                                .showDialog(activity);
                    }

                    dismissDialog();
                    if (callback != null) callback.onError(ERROR_SHARED_FOLDER, "");
                    return;
                }

                if (breakNow) {
                    dismissDialog();
                    if (callback != null) callback.onError(ERROR_BREAK, "");
                    return;
                }

                startVm(context, vmName, env, vmID, thumbnailFile, callback);
            });
        }).start();
    }

    public static void startVm(
            Context context,
            String vmName,
            String env,
            String vmID,
            String thumbnailFile,
            MainStartVMCallback callback
    ) {
        LogAnalyzer.isStopedWithError = false;

        String cleanUpCommand = " && echo '" + TAG_FINISHED_WITHOUT_ERROR + "'\nrm -r " + Config.getCacheVMPath(vmID);

        String finalCommand;

        try {
            finalCommand = ParamManager.addAudioDevWav(vmID, String.format(runCommandFormat, env));
        } catch (SecurityException e) {
            if (context instanceof Activity activity) {
                if (!activity.isFinishing() && !activity.isDestroyed())
                    activity.runOnUiThread(() -> CrashTrackerUtils.showCoreFeatureErrorDialog(activity, e));
            }

            return;
        }

        String vmCommand = finalCommand;
        finalCommand = "echo ===== COMMAND =====\necho\necho '" + finalCommand.replace("'", "\"") + "'\necho\necho ===== LOGS =====\necho\n" + finalCommand + cleanUpCommand;

        if (MainSettingsManager.getVmUi(context).equals("X11")) {
            finalCommand = "export DISPLAY=:0 && " + finalCommand;
            DisplaySystem.startDesktop(context);
        }
        Log.i(TAG, TextUtils.redactSecrets(finalCommand));

        if (breakNow) {
            dismissDialog();
            if (callback != null) callback.onError(ERROR_BREAK, "");
            return;
        }

        if (ServiceUtils.isServiceRunning(context, MainService.class)) {
            MainService.startCommand(vmID, vmName, finalCommand, context);
        } else {
            Intent serviceIntent = new Intent(context, MainService.class);
            MainService.activityContext = context;
            MainService.env = finalCommand;
            MainService.vmId = vmID;
            MainService.vmName = vmName;
            MainService.CHANNEL_ID = vmName;
            if (SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent);
            } else {
                context.startService(serviceIntent);
            }
        }

        tickForLaunch = new Runnable() {
            @Override
            public void run() {
                if (breakNow || LogAnalyzer.isStopedWithError || IOFileUtils.exists(Config.getLocalQMPSocketPath())) {
                    handlerForLaunch.removeCallbacks(this);

                    Activity activity = context instanceof Activity ? (Activity) context : null;

                    if (!breakNow && !LogAnalyzer.isStopedWithError) {
                        new Thread(() -> {
                            if (!forceDisableMigrate && FreezeManager.exist(vmID)) {
                                if (activity != null) {
                                    activity.runOnUiThread(() -> dialog.setStatus(R.string.resuming));
                                }
                                String loadMigrateResponse = FreezeManager.load(vmID);
                                Log.d(TAG, "loadMigrateResponse: " + loadMigrateResponse);

                                Boolean[] result = FreezeManager.status();

                                // Treat an unreachable/errored QMP response as
                                // failure after a grace period so this loop can
                                // never spin forever and leave the boot dialog
                                // stuck on "Resuming".
                                long migratePollingDeadline = System.currentTimeMillis() + 120_000;

                                while (!result[0] && !result[1]) {
                                    if (System.currentTimeMillis() > migratePollingDeadline) {
                                        result[1] = true;
                                        break;
                                    }
                                    try {
                                        Thread.sleep(1000);
                                    } catch (Exception ignored) {

                                    }

                                    result = FreezeManager.status();
                                }

                                if (result[0]) {
                                    FreezeManager.delete(vmID);
                                } else {
                                    QmpSender.quickShutdown();
                                    assert activity != null;
                                    activity.runOnUiThread(() -> {
                                        activity.runOnUiThread(MainStartVM::dismissDialog);

                                        new AlertDialog()
                                                .setIcon(R.drawable.error_96px)
                                                .setTitle(R.string.oops)
                                                .setMessage(R.string.vm_resume_error_note)
                                                .setOnPositiveButtonClicked(R.string.keep_and_continue, () -> {
                                                    forceDisableMigrate = true;
                                                    startNow(context, vmName, env.replace("-incoming defer", ""), vmID, thumbnailFile, dialog);
                                                })
                                                .setOnNegativeButtonClicked(R.string.remove_and_continue, () -> {
                                                    FreezeManager.delete(vmID);
                                                    startNow(context, vmName, env.replace("-incoming defer", ""), vmID, thumbnailFile, dialog);
                                                })
                                                .setOnNeutralButtonClicked(R.string.close)
                                                .setError(true)
                                                .showDialog(activity);

                                        if (callback != null) callback.onError(ERROR_RESUME, "");
                                    });

                                    return;
                                }
                            } else {
                                forceDisableMigrate = false;
                                if (activity != null)
                                    activity.runOnUiThread(() -> dialog.setStatus(R.string.booting_up));
                            }

                            QmpSender.resume();

                            RunManager.addCommand(vmID, vmCommand);

                            if (MainSettingsManager.getVmUi(context).equals("VNC")) {
                                if (MainSettingsManager.getVncExternal(context)) {
                                    Config.currentVNCServervmID = vmID;
                                    if (activity != null) {

                                        activity.runOnUiThread(() -> new AlertDialog()
                                                .setIcon(R.drawable.cast_24px)
                                                .setTitle(R.string.vnc_server)
                                                .setMessage(context.getString(R.string.running_vm_with_vnc_server_content) + " " + (Integer.parseInt(MainSettingsManager.getVncExternalDisplay(context)) + 5900) + ".")
                                                .setOnPositiveButtonClicked(R.string.ok)
                                                .showDialog((Activity) context));
                                    }
                                } else {
                                    MainVNCActivity.started = true;
                                    context.startActivity(new Intent(context, MainVNCActivity.class));
                                }
//                    } else if (MainSettingsManager.getVmUi(activity).equals("SPICE")) {
//                        //This feature is not available yet.
                            } else if (MainSettingsManager.getVmUi(context).equals("X11") && !DisplaySystem.isUseBuiltInX11()) {
                                assert activity != null;
                                activity.runOnUiThread(() -> {
                                    DisplaySystem.launch(context);
                                    VmAudioManager.stream(vmID);
                                });
                            }

                            IOFileUtils.writeString(VmFileManager.getSnapshotSh(vmID), env);

                            Log.i(TAG, "Virtual machine running.");

                            if (activity != null) {
                                activity.runOnUiThread(() -> {
                                    MainStartVM.dismissDialog();
                                    if (callback != null) callback.onStarted(STARTED_VM, "");
                                });
                            }
                        }).start();
                    } else {
                        assert activity != null;
                        activity.runOnUiThread(() -> {
                            MainStartVM.dismissDialog();
                            if (callback != null) callback.onError(ERROR_VM, "");
                        });
                    }

                    skipIDEwithARM64DialogInStartVM = false;
                    tickForLaunch = null;
                    return;
                }

                handlerForLaunch.postDelayed(this, 500);
            }
        };
        handlerForLaunch.postDelayed(tickForLaunch, 1000);

        String[] params = env.split("\\s+");
        BreadStatus.logInfo("Params:");
        Log.d("HomeStartVM", "Params:");
        for (int i = 0; i < params.length; i++) {
            BreadStatus.logInfo(i + ": " + params[i]);
            Log.d("HomeStartVM", i + ": " + params[i]);
        }
    }

    public static void startTryAgain(Context context) {
        startNow(context, lastVMName, lastEnv, lastVMID, lastThumbnailFile, dialog);
        LogAnalyzer.isTryAgain = false;
    }

    public static void startPending(Context context, MainStartVMCallback callback) {
        isLaunchFromPending = true;
        startNow(context, pendingVMName, pendingEnv, pendingVMID, pendingThumbnailFile, null, callback);
    }

    private static void showDialog(Activity activity, String vmId, String vmName, String thumbnailPath, String status) {
        if (dialog != null) {
            dialog.dismiss();
        }

        dialog = new StartVmDialog(activity, vmId, vmName, thumbnailPath);
        dialog.show(() -> breakNow = true);
        if (status != null) dialog.setStatus(status);
    }

    public static void dismissDialog() {
        if (dialog != null) dialog.dismiss();
        if (breakNow) {
            new Thread(QmpSender::shutdown).start();
        }
    }

    public static void setDefault() {
        runCommandFormat = "%s";
    }
}
