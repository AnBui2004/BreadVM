package hey.bread.vm.manager;

import static java.lang.Thread.sleep;

import android.app.Activity;
import android.util.Log;

import com.anbui.elephant.dialog.AlertDialog;
import com.anbui.elephant.dialog.ProgressDialog;
import com.anbui.elephant.utils.IOFileUtils;

import java.io.File;

import hey.bread.qemu.utils.QmpClient;
import hey.bread.vm.AppConfig;
import hey.bread.vm.R;
import hey.bread.vm.manager.qmp.QmpSender;
import hey.bread.vm.utils.DialogUtils;

public class FreezeManager {
    static final String TAG = "FreezeManager";

    public static String start(String vmId) {
        return QmpSender.send(vmId, "migrate \"exec:cat > " + VmFileManager.getSnapshotBin(vmId) + "\"");
    }

    public static Boolean[] status(String vmId) {
        Boolean[] result = new Boolean[2];
        String response = QmpClient.sendCommand(vmId, "{\"execute\": \"query-migrate\"}");

        result[0] = response != null && response.contains("\"status\": \"completed\"");
        result[1] = response != null && (!response.contains("\"status\": ") || response.contains("\"status\": \"failed\""));
        if (response != null) Log.e(TAG, "Status: " + response);
        return result;
    }

    public static String load(String vmId) {
        return QmpSender.send(vmId, "migrate_incoming \"exec:cat " + VmFileManager.getSnapshotBin(vmId) + "\"");
    }

    public static boolean exist(String vmId) {
        return IOFileUtils.exists(VmFileManager.getSnapshotBin(vmId));
    }

    public static boolean delete(String vmId) {
        IOFileUtils.delete(VmFileManager.getPath(vmId, VmFileManager.COMPILED_BATERRY_ACPI_FILE_NAME));
        IOFileUtils.delete(VmFileManager.getPath(vmId, VmFileManager.COMPILED_WIFI_CARD_ACPI_FILE_NAME));
        return IOFileUtils.delete(new File(VmFileManager.getSnapshotBin(vmId)));
    }

    public static boolean hideFile(String vmId) {
        return IOFileUtils.move(AppConfig.vmFolder + vmId + "/snapshot.bin", AppConfig.vmFolder + vmId + "/snapshot.bin.bak");
    }

    public static boolean restoreFile(String vmId) {
        return IOFileUtils.move(AppConfig.vmFolder + vmId + "/snapshot.bin.bak", AppConfig.vmFolder + vmId + "/snapshot.bin");
    }

    public static void requestPause(Activity activity, String vmId) {
        new AlertDialog()
                .setIcon(R.drawable.pause_24px)
                .setTitle(R.string.pause)
                .setMessage(R.string.pause_vm_note)
                .setOnPositiveButtonClicked(R.string.pause, () -> {
                    ProgressDialog progressDialog = new ProgressDialog(activity);
                    progressDialog.setText(activity.getString(R.string.pausing_vm_note));
                    progressDialog.setFixTextColor(true);
                    progressDialog.show();
                    new Thread(() -> {
                        VmActions.takeScreenshot(activity, vmId, false);
                        QmpSender.pause(vmId);

                        String migrateResult = start(vmId);

                        if (migrateResult == null || !migrateResult.contains("terminal does not allow synchronous migration, continuing detached")) {
                            QmpSender.resume(vmId);
                            activity.runOnUiThread(() -> {
                                DialogUtils.oopsDialog(activity, activity.getString(R.string.vm_state_save_failed_note));
                                progressDialog.reset();
                            });
                            Log.e(TAG, "Pause VM failed: " + migrateResult);
                            return;
                        }

                        Boolean[] result = status(vmId);

                        // Treat an unreachable/errored QMP response as failure
                        // after a grace period so this loop can never spin
                        // forever and leave the VM paused with a stuck dialog.
                        long migratePollingDeadline = System.currentTimeMillis() + 120_000;

                        while (!result[0] && !result[1]) {
                            if (System.currentTimeMillis() > migratePollingDeadline) {
                                result[1] = true;
                                break;
                            }
                            try {
                                sleep(1000);
                            } catch (Exception ignored) {

                            }
                            result = status(vmId);
                        }

                        if (result[1]) {
                            QmpSender.resume(vmId);
                            activity.runOnUiThread(() -> DialogUtils.oopsDialog(activity, activity.getString(R.string.vm_state_save_failed_note)));
                        } else {
                            IOFileUtils.copyFile(VmFileManager.getCompiledBatteryAcpi(activity, vmId), VmFileManager.getPath(vmId));
                            IOFileUtils.copyFile(VmFileManager.getCompiledWifiCardAcpi(activity, vmId), VmFileManager.getPath(vmId));

                            QmpSender.quickShutdown(vmId);
                        }

                        activity.runOnUiThread(progressDialog::reset);
                    }).start();
                })
                .setOnNegativeButtonClicked(R.string.cancel)
                .showDialog(activity);
    }
}
