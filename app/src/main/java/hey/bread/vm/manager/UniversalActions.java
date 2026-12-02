package hey.bread.vm.manager;

import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelStoreOwner;

import com.anbui.elephant.database.DataCoordinationCenter;
import com.anbui.elephant.dialog.AlertDialog;
import com.anbui.elephant.dialog.ProgressDialog;
import com.anbui.elephant.utils.IOFileUtils;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonParser;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import hey.bread.qemu.Config;
import hey.bread.qemu.MainSettingsManager;
import hey.bread.vm.AppConfig;
import hey.bread.vm.R;
import hey.bread.vm.main.core.Event;
import hey.bread.vm.main.core.MainConfigs;
import hey.bread.vm.main.core.SharedViewModel;
import com.anbui.elephant.database.bread.DataItem;
import hey.bread.vm.manager.database.DatabaseCenter;
import com.anbui.elephant.database.DatabaseManager;
import com.anbui.elephant.database.DatabaseTree;
import hey.bread.vm.manager.qmp.QmpSender;
import hey.bread.vm.utils.DialogUtils;
import hey.bread.vm.utils.JSONUtils;

public class UniversalActions {
    public static void setArch(@NonNull String _arch, Activity _activity) {
        switch (_arch) {
            // Rom store use "i386"
            case MainSettingsManager.I386_ARCH, "i386":
                MainSettingsManager.setArchI386(_activity);
                break;
            case MainSettingsManager.ARM64_ARCH:
                MainSettingsManager.setArchArm64(_activity);
                break;
            // Rom store use "PowerPC"
            case MainSettingsManager.PPC_ARCH, "PowerPC":
                MainSettingsManager.setArchPpc(_activity);
                break;
            default:
                MainSettingsManager.setArchX86_64(_activity);
                break;
        }
    }

    public static int restoreAll() {
        if (!JSONUtils.isValidVmList()) return 0;

        String tempDatabaseRaw = IOFileUtils.read(AppConfig.databaseFile);
        if (tempDatabaseRaw == null || !JSONUtils.isValidVmList(tempDatabaseRaw)) return 0;
        JsonArray arr = JsonParser.parseString(tempDatabaseRaw).getAsJsonArray();

        tempDatabaseRaw = IOFileUtils.read(DatabaseTree.getBranchPath());
        JsonArray arrMainBranch;
        if (tempDatabaseRaw != null && JSONUtils.isValidVmList(tempDatabaseRaw)) {
            arrMainBranch = JsonParser.parseString(tempDatabaseRaw).getAsJsonArray();
        } else {
            arrMainBranch = new JsonArray();
        }

        File[] vmFolders = new File(AppConfig.vmFolder).listFiles();
        if (vmFolders == null) return 0;
        List<String> restoredVms = new ArrayList<>();
        for (File f : vmFolders) {
            if (VmFileManager.isHidden(f.getName()) && IOFileUtils.exists(VmFileManager.getConfigFile(f.getName()))) {
                String vmConfig = IOFileUtils.read(VmFileManager.getConfigFile(f.getName()));
                if (vmConfig != null && JSONUtils.isValidFromString(vmConfig)) {
                    if (VmFileManager.isHidden(f.getName()))
                        VmFileManager.visible(f.getName());
                    arr.add(JsonParser.parseString(vmConfig));
                    arrMainBranch.add(JsonParser.parseString(vmConfig));
                    restoredVms.add(f.getName().replace("_", ""));
                }
            }
        }

        String finalvmList = new Gson().toJson(arr);
        String mainBranchList = new Gson().toJson(arrMainBranch);

        for (int i = 0; i < restoredVms.size(); i++) {
            if (finalvmList.contains(VmFileManager.getPathHide(restoredVms.get(i)))) {
                finalvmList = VmFileManager.replaceToShow(restoredVms.get(i), finalvmList);
                mainBranchList = VmFileManager.replaceToShow(restoredVms.get(i), mainBranchList);
            }
        }

        IOFileUtils.writeString(AppConfig.databaseFile, finalvmList);
        IOFileUtils.writeString(DatabaseTree.getBranchPath(), mainBranchList);
        return restoredVms.size();
    }

    public static int cleanUp() {
        int cleared = 0;
        File[] vmFolders = new File(AppConfig.vmFolder).listFiles();
        if (vmFolders == null) return 0;
        for (File f : vmFolders) {
            if (!VmFileManager.isInUse(f.getName())) {
                if (VmFileManager.isHidden(f.getName())) {
                    IOFileUtils.delete(new File(f.getAbsolutePath()));
                    cleared++;
                } else if (!IOFileUtils.exists(VmFileManager.getConfigFile(f.getName()))) {
                    IOFileUtils.moveFile(f.getAbsolutePath(), AppConfig.recycleBinDirectory);
                    cleared++;
                }
            }
        }
        return cleared;
    }

    public static int moveAllBrokenToRecycleBin() {
        if (!IOFileUtils.exists(AppConfig.vmFolder)) return 0;
        int moved = 0;
        IOFileUtils.makeDirectory(AppConfig.recycleBinDirectory);
        String vmList = IOFileUtils.read(AppConfig.databaseFile);
        if (vmList != null && !vmList.isEmpty()) {
            File[] vmFolders = new File(AppConfig.vmFolder).listFiles();
            if (vmFolders == null) return 0;
            for (File f : vmFolders) {
                // If it is not in VM list, is not a hidden VM and the VM's config data is valid.
                if (!vmList.contains(f.getName()) && !(VmFileManager.isHidden(f.getName()) && JSONUtils.isValidFromFile(VmFileManager.getConfigFile(f.getName())))) {
                    IOFileUtils.moveFile(f.getAbsolutePath(), AppConfig.recycleBinDirectory);
                    moved++;
                }
            }
        }
        return moved;
    }
    
    static boolean isKeptSomeFiles = false;

    public static void requestDeleteVm(String vmName, String vmId, Activity activity) {
        new AlertDialog()
                .setIcon(R.drawable.delete_24px)
                .setTitle(activity.getString(R.string.remove) + " " + vmName)
                .setMessage(R.string.remove_vm_content)
                .setOnPositiveButtonClicked(R.string.remove_and_do_not_keep_files, () -> {
                    ProgressDialog progressDialog = new ProgressDialog(activity);
                    progressDialog.setText(activity.getString(R.string.just_a_moment));
                    progressDialog.show();

                    new Thread(() -> {
                        isKeptSomeFiles = false;
                        boolean result = deleteVm(activity, vmId, false);
                        activity.runOnUiThread(() -> new Handler(Looper.getMainLooper()).postDelayed(() -> {
                            progressDialog.reset();

                            SharedViewModel sharedViewModel = new ViewModelProvider((ViewModelStoreOwner) activity).get(SharedViewModel.class);
                            sharedViewModel.requestRefreshVmList.setValue(new Event<>(false));

                            if (!result) {
                                DialogUtils.oopsDialog(activity, activity.getString(R.string.an_error_occurred_while_deleting_the_vm));
                            } else if (isKeptSomeFiles) {
                                new AlertDialog()
                                        .setIcon(R.drawable.check_24px)
                                        .setTitle(R.string.done)
                                        .setMessage(R.string.the_vm_files_were_retained_because_they_are_still_being_used_elsewhere)
                                        .setOnPositiveButtonClicked(R.string.ok)
                                        .showDialog(activity);
                            }
                        }, 500));
                    }).start();
                })
                .setOnNegativeButtonClicked(R.string.remove_but_keep_files, () -> {
                    ProgressDialog progressDialog = new ProgressDialog(activity);
                    progressDialog.setText(activity.getString(R.string.just_a_moment));
                    progressDialog.show();

                    new Thread(() -> {
                        boolean result = deleteVm(activity, vmId, true);
                        activity.runOnUiThread(() -> new Handler(Looper.getMainLooper()).postDelayed(() -> {
                            progressDialog.reset();

                            SharedViewModel sharedViewModel = new ViewModelProvider((ViewModelStoreOwner) activity).get(SharedViewModel.class);
                            sharedViewModel.requestRefreshVmList.setValue(new Event<>(false));

                            if (!result)
                                DialogUtils.oopsDialog(activity, activity.getString(R.string.an_error_occurred_while_deleting_the_vm));
                        }, 500));
                    }).start();
                })
                .setOnNeutralButtonClicked(R.string.cancel)
                .setError(true)
                .setNegativeBehavior(true)
                .showDialog(activity);
    }

    public static boolean deleteVm(Context context, String vmId, boolean isKeepFiles) {
        // Resolve the position at execution time. Resolving it when the
        // confirmation dialog opens (the old int overload) left a window in
        // which addToVMList's insert-at-index-0 (import/clone/creation
        // finishing while the dialog is up) shifts every index, so the
        // captured position would remove and delete a different VM's entry
        // and folder.
        if (vmId == null || vmId.isEmpty()) return false;
        int position = DatabaseManager.getPosition(AppConfig.databaseFile, vmId);
        if (position < 0) return false;
        return deleteVm(context, position, vmId, isKeepFiles);
    }

    private static boolean deleteVm(Context context, int position, String knownVmId, boolean isKeepFiles) {
        String id = knownVmId;

        ArrayList<DataItem> list = DataCoordinationCenter.get();
        if (list == null) return false;

        ArrayList<DataItem> listBranch = DatabaseTree.getList(MainConfigs.currentBranch);
        if (listBranch == null) return false;

        if (id != null && !id.isEmpty()) {
            DatabaseManager.delete(list, id);
            DatabaseManager.delete(listBranch, id);
        } else {
            id = listBranch.get(position).getId();
            DatabaseManager.delete(list, id);
            listBranch.remove(position);
        }

        if (id == null || id.isEmpty()) return false;

        String oldVmId = Config.vmID;
        Config.vmID = id;

        QmpSender.shutdown();

        try {
            Thread.sleep(500);
        } catch (InterruptedException ignored) {

        }

        String rawData = new Gson().toJson(list);
        String rawDataBranch = new Gson().toJson(listBranch);

        boolean isCompleted;
        if (isKeepFiles) {
            isCompleted = VmFileManager.hide(id);
            if (isCompleted && DatabaseCenter.isInUseByOther(id, rawData)) {
                rawData = VmFileManager.replaceToHide(id, rawData);
                rawDataBranch = VmFileManager.replaceToHide(id, rawDataBranch);
            }
        } else {
            if (DatabaseCenter.isInUseByOther(id, rawData)) {
                isKeptSomeFiles = true;
                isCompleted = VmFileManager.hide(id);
                if (isCompleted) {
                    rawData = VmFileManager.replaceToHide(id, rawData);
                    rawDataBranch = VmFileManager.replaceToHide(id, rawDataBranch);
                }
            } else {
                isCompleted = VmFileManager.delete(context, id);
            }
        }

        if (isCompleted)
            isCompleted = IOFileUtils.writeString(AppConfig.databaseFile, rawData);

        if (isCompleted)
            isCompleted = IOFileUtils.writeString(DatabaseTree.getBranchPath(MainConfigs.currentBranch), rawDataBranch);

        Config.vmID = oldVmId;

        return isCompleted;
    }
}
