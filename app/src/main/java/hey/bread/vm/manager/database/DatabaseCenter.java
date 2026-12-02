package hey.bread.vm.manager.database;

import com.anbui.elephant.database.DataCoordinationCenter;
import com.anbui.elephant.database.DatabaseFixer;
import com.anbui.elephant.database.DatabaseManager;

import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelStoreOwner;

import com.anbui.elephant.database.IdManager;
import com.anbui.elephant.dialog.AlertDialog;
import com.anbui.elephant.dialog.ProgressDialog;
import com.anbui.elephant.utils.IOFileUtils;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonParser;

import java.io.File;
import java.util.ArrayList;

import hey.bread.vm.AppConfig;
import hey.bread.vm.R;
import hey.bread.vm.main.core.Event;
import hey.bread.vm.main.core.MainConfigs;
import hey.bread.vm.main.core.SharedViewModel;
import com.anbui.elephant.database.bread.DataItem;
import hey.bread.vm.manager.UniversalActions;
import hey.bread.vm.manager.VmFileManager;
import hey.bread.vm.utils.JSONUtils;

public class DatabaseCenter {
    public static String generateId() {
        String result;

        do result = IdManager.generate();
        while (IOFileUtils.exists(AppConfig.vmFolder + result));

        return result;
    }

    public static boolean isInUseByOther(String vmId) {
        ArrayList<DataItem> list = DataCoordinationCenter.get();
        if (list == null || list.isEmpty()) return false;
        DatabaseManager.delete(list, vmId);
        String rawData = new Gson().toJson(list);
        return rawData.contains(VmFileManager.quickGetPath(vmId));
    }

    public static boolean isInUseByOther(String vmId, String listRaw) {
        return listRaw.contains(VmFileManager.quickGetPath(vmId));
    }

    public static boolean check(Context context, boolean showDialog) {
        if (!DataCoordinationCenter.check(MainConfigs.currentBranch)) {
            if (showDialog) {
                new AlertDialog()
                        .setIcon(R.drawable.build_24px)
                        .setTitle(R.string.problem_has_been_detected)
                        .setMessage(R.string.need_fix_json_before_create)
                        .setOnPositiveButtonClicked(R.string.continuetext, () -> {
                            ProgressDialog progressDialog = new ProgressDialog(context);
                            progressDialog.show();
                            new Thread(() -> {
                                int result = fix(MainConfigs.currentBranch);
                                new Handler(Looper.getMainLooper()).post(() -> {
                                    progressDialog.reset();

                                    if (context instanceof Activity activity)
                                        showFixedResult(activity, result);

                                    DataItem dataMainRoms = new DataItem();
                                    dataMainRoms.setId(MainConfigs.currentBranch);

                                    SharedViewModel sharedViewModel = new ViewModelProvider((ViewModelStoreOwner) context).get(SharedViewModel.class);
                                    sharedViewModel.loadBranch.setValue(new Event<>(dataMainRoms));
                                });
                            }).start();
                        })
                        .setOnNegativeButtonClicked(R.string.cancel)
                        .setError(true)
                        .showDialog((Activity) context);
            }

            return false;
        }

        return true;
    }

    public static int fix(String branch) {
        if (DatabaseFixer.needRebuild()) {
            if (!JSONUtils.isValidVmList() && rebuildDataBase() == -1)
                return -1; // When saving the file fails.
        }

        int result = DatabaseFixer.fix(branch);

        UniversalActions.moveAllBrokenToRecycleBin();

        return result;
    }

    public static void showFixedResult(Activity activity, int result) {
        new AlertDialog()
                .setIcon(result == 0 ? R.drawable.error_96px : R.drawable.check_24px)
                .setTitle(result == 0 ? R.string.oops : R.string.done)
                .setMessage(result == 0 ? R.string.roms_data_json_fixed_unsuccessfully : R.string.roms_data_json_fixed_successfully)
                .setOnPositiveButtonClicked(R.string.ok)
                .showDialog(activity);
    }

    public static int rebuildDataBase() {
        JsonArray arr = new JsonArray();
        int addedCount = 0;
        File vmFolder = new File(AppConfig.vmFolder);
        if (vmFolder.listFiles() != null && vmFolder.listFiles().length > 0)
            for (File f : vmFolder.listFiles()) {
                if (f != null && IOFileUtils.exists(VmFileManager.getConfigFile(f.getName()))) {
                    String rawData = IOFileUtils.read(VmFileManager.getConfigFile(f.getName()));
                    if (rawData != null && JSONUtils.isValidFromString(rawData)) {
                        arr.add(JsonParser.parseString(rawData));
                        addedCount++;
                    }
                }
            }

        if (!IOFileUtils.writeString(AppConfig.databaseFile, addedCount > 0 ? arr.toString() : "[]"))
            return -1;

        return addedCount;
    }
}
