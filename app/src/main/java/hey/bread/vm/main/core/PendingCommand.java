package hey.bread.vm.main.core;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import com.anbui.elephant.utils.IOFileUtils;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import hey.bread.qemu.Config;
import hey.bread.vm.AppConfig;
import hey.bread.vm.R;
import hey.bread.vm.main.vms.DataMainRoms;
import hey.bread.vm.manager.database.DatabaseCenter;
import hey.bread.vm.manager.database.VmListManager;
import hey.bread.vm.manager.param.ParamGenerator;
import hey.bread.vm.manager.SafetyManager;
import hey.bread.vm.manager.VmFileManager;
import hey.bread.vm.manager.database.IdManager;
import hey.bread.vm.utils.DialogUtils;
import hey.bread.vm.utils.FileUtils;
import hey.bread.terminal.Terminal2;
import hey.bread.vm.utils.JSONUtils;
import hey.bread.vm.utils.TextUtils;

public class PendingCommand {
    private static final String TAG = "PendingCommand";
    public static String command = "";

    public static void runNow(Activity activity) {
        if (command != null && !command.isEmpty()) {
            Log.d(TAG, "runNow: " + TextUtils.redactSecrets(command));

            int safetyCode = SafetyManager.checkCommand(command);

            if (safetyCode != SafetyManager.VALID) {
                DialogUtils.oneDialog(
                        activity,
                        activity.getString(R.string.problem_has_been_detected),
                        activity.getString(R.string.harmful_command_was_detected) + " " + activity.getResources().getString(R.string.reason) + ": " + SafetyManager.getReason(activity, safetyCode),
                        activity.getString(R.string.ok),
                        true,
                        R.drawable.verified_user_24px,
                        true,
                        null,
                        null
                );

                command = "";
            } else {
                if (command.startsWith("qemu-img")) {
                    Terminal2 terminal2 = new Terminal2(activity);
                    terminal2.setShowProgressDialog(true);
                    terminal2.execute(command, new Terminal2.Terminal2Callback() {
                        @Override
                        public void onRunning(String command, String newLine) {
                            // Nothing to do.
                        }

                        @Override
                        public void onFinished(String command, String log, int status) {
                            new Handler(Looper.getMainLooper()).post(() -> {
                                if (status == terminal2.SUCCESS) {
                                    Toast.makeText(activity, activity.getResources().getString(R.string.done), Toast.LENGTH_LONG).show();
                                } else {
                                    Toast.makeText(activity, activity.getResources().getString(R.string.an_error_occurred_while_creating_the_virtual_drive), Toast.LENGTH_LONG).show();
                                }
                            });
                        }

                        @Override
                        public void onError(String command, Exception exception) {
                            new Handler(Looper.getMainLooper()).post(() -> Toast.makeText(activity, activity.getResources().getString(R.string.an_error_occurred_while_creating_the_virtual_drive), Toast.LENGTH_LONG).show());
                        }
                    });

                    command = "";
                } else if (command.startsWith("qemu-system")) {
                    Log.i(TAG, "Run VM...");

                    Config.vmID = "quick_run_" + IdManager.generateVmId();
                    new Thread(() -> {
                        VmFileManager.removeTemp(activity, Config.vmID);

                        String env = ParamGenerator.env(activity, command, "", true);
                        IOFileUtils.makeDirectory(AppConfig.vmFolder + Config.vmID);
                        activity.runOnUiThread(() -> {
                            MainStartVM.startNow(activity, "Quick run", env, Config.vmID, null, null);
                            command = "";
                        });
                    }).start();
                }
            }
        }
    }

    public static String vmId;
    public static String vmConfig;
    public static String paramsNotebookConfig;
    public static boolean forceCreate;

    public static String rom;

    public static boolean addVm() {
        if (
                PendingCommand.vmId == null ||
                        PendingCommand.vmConfig == null ||
                        PendingCommand.paramsNotebookConfig == null
        ) return false;

        return addVm(PendingCommand.vmId, PendingCommand.vmConfig, PendingCommand.paramsNotebookConfig, PendingCommand.forceCreate);
    }

    public static boolean addVm(String vmId, String vmConfig, String paramsNotebookConfig, boolean forceCreate) {
        if (!IOFileUtils.exists(AppConfig.romsdatajson))
            if (!IOFileUtils.writeString(AppConfig.romsdatajson, "[]")) return false;

        if (!JSONUtils.isValidFromFile(AppConfig.romsdatajson))  return false;

        String vmIdReady = vmId.isEmpty() ? IdManager.generateVmId() : vmId;
        DataMainRoms data = new Gson().fromJson(vmConfig, new TypeToken<DataMainRoms>() {
        }.getType());
        data.id = vmIdReady;
        if (!forceCreate && DatabaseCenter.isItemExist(vmIdReady)) {
            if (!DatabaseCenter.edit(data)) return false;
        } else {
            if (!IOFileUtils.isEmpty(VmFileManager.quickGetPath(vmIdReady ))) vmIdReady  = IdManager.generateVmId();
            if (!VmListManager.isValidId(vmIdReady)) return false;
            if (!DatabaseCenter.add(data)) return false;

            PendingCommand.forceCreate = true;
        }

        return IOFileUtils.writeString(VmFileManager.getCreateCommandConfigFile(vmIdReady), paramsNotebookConfig);
    }
}
