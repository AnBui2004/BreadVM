package hey.bread.vm.manager.database;

import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelStoreOwner;

import com.anbui.elephant.dialog.AlertDialog;
import com.anbui.elephant.dialog.ProgressDialog;
import com.anbui.elephant.utils.IOFileUtils;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonParser;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import hey.bread.vm.AppConfig;
import hey.bread.vm.R;
import hey.bread.vm.main.core.Event;
import hey.bread.vm.main.core.MainConfigs;
import hey.bread.vm.main.core.SharedViewModel;
import hey.bread.vm.main.vms.DataMainRoms;
import hey.bread.vm.manager.UniversalActions;
import hey.bread.vm.manager.VmFileManager;
import hey.bread.vm.store.RomInfo;
import hey.bread.vm.utils.DialogUtils;
import hey.bread.vm.utils.JSONUtils;

public class DatabaseCenter {
    public static boolean check() {
        return DatabaseManager.read(AppConfig.romsdatajson) != null
                && DatabaseManager.read(VmTree.getBranchPath(MainConfigs.currentBranch)) != null;
    }

    public static ArrayList<DataMainRoms> get() {
        return DatabaseManager.read(AppConfig.romsdatajson);
    }

    public static String getRaw() {
        return IOFileUtils.read(AppConfig.romsdatajson);
    }

    public boolean write(ArrayList<DataMainRoms> list) {
        if (list == null) return false;
        return DatabaseManager.write(AppConfig.romsdatajson, list);
    }

    public static boolean add(DataMainRoms item) {
        if (item == null || item.id == null || item.id.isEmpty()) return false;
        long now = System.currentTimeMillis();
        item.created = now;
        item.edited = now;
        IOFileUtils.writeString(VmFileManager.getConfigFile(item.id), new Gson().toJson(item));
        return DatabaseManager.add(AppConfig.romsdatajson, item, true) && VmTree.add(MainConfigs.currentBranch, item);
    }

    public static boolean edit(DataMainRoms item) {
        if (item == null || item.id == null || item.id.isEmpty()) return false;
        item.edited = System.currentTimeMillis();
        IOFileUtils.writeString(VmFileManager.getConfigFile(item.id), new Gson().toJson(item));
        return DatabaseManager.set(AppConfig.romsdatajson, item, true) && VmTree.edit(MainConfigs.currentBranch, item);
    }

    public static boolean delete(String vmId) {
        if (vmId == null || vmId.isEmpty()) return false;
        return DatabaseManager.delete(AppConfig.romsdatajson, vmId) && VmTree.delete(MainConfigs.currentBranch, vmId);
    }

    public static boolean delete(int position) {
        ArrayList<DataMainRoms> listBranch = VmTree.getList(MainConfigs.currentBranch);

        if (
                listBranch == null
                        || listBranch.get(position) == null
                        || listBranch.get(position).id == null
                        || listBranch.get(position).id.isEmpty()
        )
            return false;

        return delete(listBranch.get(position).id);
    }

    public static boolean isItemExist(String vmId) {
        return DatabaseManager.isExist(AppConfig.romsdatajson, vmId);
    }

    public static int getPosition(String vmId) {
        return DatabaseManager.getPosition(AppConfig.romsdatajson, vmId);
    }

    public static boolean isInUseByOther(String vmId) {
        ArrayList<DataMainRoms> list = get();
        if (list == null || list.isEmpty()) return false;
        DatabaseManager.delete(list, vmId);
        String rawData = new Gson().toJson(list);
        return rawData.contains(VmFileManager.quickGetPath(vmId));
    }

    public static boolean isInUseByOther(String vmId, String listRaw) {
        return listRaw.contains(VmFileManager.quickGetPath(vmId));
    }

    public static boolean check(Context context, boolean showDialog) {
        if (!check()) {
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

                                    DataMainRoms dataMainRoms = new DataMainRoms();
                                    dataMainRoms.id = MainConfigs.currentBranch;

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
        String finalBranch = (branch == null || branch.isEmpty()) ? VmTree.MAIN_BRANCH : branch;
        if (!JSONUtils.isValidVmList() || finalBranch.equals(VmTree.MAIN_BRANCH)) {
            if (!JSONUtils.isValidVmList() && rebuildDataBase() == -1)
                return -1; // When saving the file fails.

            VmTree.createBackup(VmTree.MAIN_BRANCH);
            IOFileUtils.delete(VmTree.getBranchPath());
            IOFileUtils.copyFile(AppConfig.romsdatajson, AppConfig.vmTree, VmTree.MAIN_BRANCH + ".json");
            ArrayList<DataMainRoms> list = VmTree.getList();
            return list != null ? list.size() : -1;
        }

        File[] listBranchFiles = new File(AppConfig.vmTree).listFiles();

        if (listBranchFiles == null || listBranchFiles.length == 0)
            return fix(VmTree.MAIN_BRANCH);

        Set<String> availableIds = new HashSet<>();
        for (File file : listBranchFiles) {
            if (file.isFile() && file.getName().endsWith(".json") && !file.getName().equals(finalBranch + ".json")) {
                if (JSONUtils.isValidVmList(IOFileUtils.read(file.getAbsolutePath()))) {
                    ArrayList<DataMainRoms> getVmList = VmTree.getList(file.getName().replace(".json", ""));
                    if (getVmList != null && !getVmList.isEmpty())
                        for (DataMainRoms vm : getVmList)
                            availableIds.add(vm.id);
                } else {
                    String rawData = IOFileUtils.read(file.getAbsolutePath());
                    if (rawData != null) {
                        Matcher matcher = Pattern.compile("\"vmID\"\\s*:\\s*\"(.*?)\"").matcher(rawData);
                        while (matcher.find()) {
                            availableIds.add(matcher.group(1));
                        }
                    }
                }
            }
        }

        if (availableIds.isEmpty()) return -1;

        if (!IOFileUtils.writeString(AppConfig.vmTree, finalBranch + ".json", "[]")) return -1;

        for (File file : listBranchFiles) {
            if (file.isFile() && file.getName().endsWith(".json") && !file.getName().equals(finalBranch + ".json")) {
                String branchId = file.getName().replace(".json", "");
                if (!finalBranch.equals(branchId) && !availableIds.contains(branchId) && VmListManager.isValidId(branchId)) {
                    VmTree.createBranch(finalBranch, branchId);
                }
            }
        }

        List<DataMainRoms> dataBase = DatabaseCenter.get();
        if (dataBase == null || dataBase.isEmpty()) return -1;

        for (DataMainRoms vm : dataBase) {
            if (!availableIds.contains(vm.id)) {
                VmTree.add(finalBranch, vm);
            }
        }

        UniversalActions.moveAllBrokenToRecycleBin();

        return JSONUtils.isValidVmList(IOFileUtils.read(VmTree.getBranchPath())) ? VmTree.getList(finalBranch).size() : -1;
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

        if (!IOFileUtils.writeString(AppConfig.romsdatajson, addedCount > 0 ? arr.toString() : "[]"))
            return -1;

        return addedCount;
    }
}
