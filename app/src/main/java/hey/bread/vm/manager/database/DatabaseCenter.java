package hey.bread.vm.manager.database;

import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelStoreOwner;

import com.google.gson.Gson;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import hey.bread.vm.AppConfig;
import hey.bread.vm.R;
import hey.bread.vm.VMManager;
import hey.bread.vm.main.core.Event;
import hey.bread.vm.main.core.MainConfigs;
import hey.bread.vm.main.core.SharedViewModel;
import hey.bread.vm.main.vms.DataMainRoms;
import hey.bread.vm.manager.VmFileManager;
import hey.bread.vm.utils.DialogUtils;
import hey.bread.vm.utils.FileUtils;
import hey.bread.vm.utils.JSONUtils;
import hey.bread.vm.utils.ProgressDialog;

public class DatabaseCenter {
    public static ArrayList<DataMainRoms> get() {
        return DatabaseManager.read(AppConfig.romsdatajson);
    }

    public static String getRaw() {
        return FileUtils.read(AppConfig.romsdatajson);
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
        FileUtils.writeString(VmFileManager.getConfigFile(item.id), new Gson().toJson(item));
        return DatabaseManager.add(AppConfig.romsdatajson, item, true) && VmTree.add(MainConfigs.currentBranch, item);
    }

    public static boolean edit(DataMainRoms item) {
        if (item == null || item.id == null || item.id.isEmpty()) return false;
        item.edited = System.currentTimeMillis();
        FileUtils.writeString(VmFileManager.getConfigFile(item.id), new Gson().toJson(item));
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

    public static boolean checkDataList(Context context, String branch, boolean showDialog) {
        if (!JSONUtils.isValidVmList() || !JSONUtils.isValidVmList(FileUtils.read(VmTree.getBranchPath(branch)))) {
            if (showDialog) {
                DialogUtils.twoDialog(context, context.getString(R.string.problem_has_been_detected), context.getString(R.string.need_fix_json_before_create), context.getString(R.string.continuetext), context.getString(R.string.cancel), true, R.drawable.build_24px, true,
                        () -> {
                            ProgressDialog progressDialog = new ProgressDialog(context);
                            progressDialog.show();
                            new Thread(() -> {
                                int result = fix(branch);
                                new Handler(Looper.getMainLooper()).post(() -> {
                                    progressDialog.reset();

                                    VMManager.restoredVMs = result;
                                    if (context instanceof Activity activity)
                                        VMManager.fixRomsDataJsonResult(activity);

                                    DataMainRoms dataMainRoms = new DataMainRoms();
                                    dataMainRoms.id = MainConfigs.currentBranch;

                                    SharedViewModel sharedViewModel = new ViewModelProvider((ViewModelStoreOwner) context).get(SharedViewModel.class);
                                    sharedViewModel.loadBranch.setValue(new Event<>(dataMainRoms));
                                });
                            }).start();
                        },
                        null, null);
            }

            return false;
        }

        return true;
    }

    public static int fix(String branch) {
        String finalBranch = (branch == null || branch.isEmpty()) ? VmTree.MAIN_BRANCH : branch;
        if (!JSONUtils.isValidVmList() || finalBranch.equals(VmTree.MAIN_BRANCH)) {
            if (!JSONUtils.isValidVmList()) VMManager.startFixRomsDataJson();
            FileUtils.move(AppConfig.vmTree, AppConfig.vmTree + ".old");
            FileUtils.copyFile(AppConfig.romsdatajson, VmTree.getBranchPath());
            ArrayList<DataMainRoms> list = VmTree.getList();
            return list != null ? list.size() : -1;
        }

        File[] listBranchFiles = new File(VmTree.getBranchPath()).listFiles();

        if (listBranchFiles == null || listBranchFiles.length == 0)
            return fix(VmTree.MAIN_BRANCH);

        Set<String> availableIds = new HashSet<>();
        for (File file : listBranchFiles) {
            if (file.isFile() && file.getName().endsWith(".json") && !file.getName().equals(finalBranch + ".json")) {
                if (JSONUtils.isValidVmList(FileUtils.read(file.getAbsolutePath()))) {
                    ArrayList<DataMainRoms> getVmList = VmTree.getList(file.getName().replace(".json", ""));
                    if (getVmList != null && !getVmList.isEmpty())
                        for (DataMainRoms vm : getVmList)
                            availableIds.add(vm.id);
                } else {
                    String rawData = FileUtils.read(file.getAbsolutePath());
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

        if (!FileUtils.writeString(AppConfig.vmTree, finalBranch + ".json", "[]")) return -1;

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

        return JSONUtils.isValidVmList(FileUtils.read(VmTree.getBranchPath())) ? VmTree.getList(finalBranch).size() : -1;
    }
}
