package hey.bread.vm.manager;

import android.content.Context;
import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import com.google.gson.reflect.TypeToken;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;

import hey.bread.vm.AppConfig;
import hey.bread.vm.VMManager;
import hey.bread.vm.main.vms.DataMainRoms;
import hey.bread.vm.settings.SettingsData;
import hey.bread.vm.utils.FileUtils;
import hey.bread.vm.utils.JSONUtils;

public class VmTree {
    public static final String TAG = "VmTree";
    public static final String MAIN_BRANCH = "main";

    public static boolean add(String branch, DataMainRoms vmConfig) {
        if (!FileUtils.isFileExists(getBranchPath(branch))) {
            if (!FileUtils.writeToFile(AppConfig.vmTree, branch + ".json", "[]"))
                return false;
        }

        String vmListJson = FileUtils.readAFile(getBranchPath(branch));
        if (!JSONUtils.isValidFromString(vmListJson)) return false;

        ArrayList<DataMainRoms> vmList = getList(branch);

        if (vmList == null) return false;

        vmList.add(0, vmConfig);
        return FileUtils.writeToFile(AppConfig.vmTree, branch + ".json", new Gson().toJson(vmList));
    }

    public static boolean edit(String branch, DataMainRoms vmConfig) {
        if (!FileUtils.isFileExists(getBranchPath(branch))) {
            if (!FileUtils.writeToFile(AppConfig.vmTree, branch + ".json", "[]"))
                return false;
        }

        String vmListJson = FileUtils.readAFile(getBranchPath(branch));
        if (!JSONUtils.isValidFromString(vmListJson)) return false;

        ArrayList<DataMainRoms> vmList = getList(branch);

        if (vmList == null) return false;

        int position = getPotision(branch, vmConfig.vmID);

        if (position >= 0 && position < vmList.size()) {
            vmList.set(position, vmConfig);
        } else {
            return add(branch, vmConfig);
        }

        return FileUtils.writeToFile(AppConfig.vmTree, branch + ".json", new Gson().toJson(vmList));
    }

    public static boolean move(String branch, DataMainRoms vmConfig, String newBranch) {
        if (!add(newBranch, vmConfig)) return false;
        return delete(branch, vmConfig.vmID);
    }

    public static boolean delete(String branch, String vmId) {
        if (!FileUtils.isFileExists(getBranchPath(branch))) {
            if (!FileUtils.writeToFile(AppConfig.vmTree, branch + ".json", "[]"))
                return false;
        }

        String vmListJson = FileUtils.readAFile(getBranchPath(branch));
        if (!JSONUtils.isValidFromString(vmListJson)) return false;
        JsonArray arr = JsonParser.parseString(vmListJson).getAsJsonArray();
        if (arr == null || arr.isEmpty()) return false;
        int position = getPotision(branch, vmId);
        if (position < 0 || position > arr.size() - 1) return false;
        arr.remove(position);
        return FileUtils.writeToFile(AppConfig.vmTree, branch + ".json", new Gson().toJson(arr));
    }

    public static boolean delete(String branch, int position) {
        if (!FileUtils.isFileExists(getBranchPath(branch))) {
            if (!FileUtils.writeToFile(AppConfig.vmTree, branch + ".json", "[]"))
                return false;
        }

        String vmListJson = FileUtils.readAFile(getBranchPath(branch));
        if (!JSONUtils.isValidFromString(vmListJson)) return false;
        JsonArray arr = JsonParser.parseString(vmListJson).getAsJsonArray();
        if (arr == null || arr.isEmpty()) return false;
        if (position < 0 || position > arr.size() - 1) return false;
        arr.remove(position);
        return FileUtils.writeToFile(AppConfig.vmTree, branch + ".json", new Gson().toJson(arr));
    }

    public static boolean delete(String vmId) {
        File[] branchFiles = new File(AppConfig.vmTree).listFiles();
        if (branchFiles != null) {
            for (File f : branchFiles) {
                if (f.isFile() && f.getName().endsWith(".json")) {
                    if (delete(f.getName().replace(".json", ""), vmId)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    public static int getPotision(String branch, String vmId) {
        String vmJsonListContent = FileUtils.readAFile(getBranchPath(branch));

        if (!JSONUtils.isValidFromString(vmJsonListContent) || vmId.isEmpty()) return -1;

        ArrayList<HashMap<String, Object>> vmList;

        try {
            vmList = new Gson().fromJson(vmJsonListContent, new TypeToken<ArrayList<HashMap<String, Object>>>() {
            }.getType());
        } catch (JsonSyntaxException e) {
            return -1;
        }

        if (vmList == null) return -1;

        for (int _repeat = 0; _repeat < vmList.size(); _repeat++) {
            if (vmList.get(_repeat).containsKey("vmID")
                    && Objects.requireNonNull(vmList.get(_repeat).get("vmID")).toString().equals(vmId)) {
                Log.i(TAG, "findVmPotision: " + vmId + " - YES.");
                return _repeat;
            }
        }

        Log.i(TAG, "findVmPotision: " + vmId + " - NO.");
        return -1;
    }

    public static boolean createFolder(String branch, String folderName) {
        DataMainRoms folderConfig = new DataMainRoms();
        folderConfig.itemName = folderName;
        folderConfig.vmID = VMManager.idGenerator() + VMManager.idGenerator();
        folderConfig.isFolder = true;
        return add(branch, folderConfig);
    }

    public static boolean pin(String branch, DataMainRoms folderConfig) {
        folderConfig.pin = !folderConfig.pin;
        return edit(branch, folderConfig);
    }

    public static boolean rename(String branch, DataMainRoms folderConfig, String newFolderName) {
        folderConfig.itemName = newFolderName;
        return edit(branch, folderConfig);
    }

    public static boolean deleteFolder(String branch, String folderId) {
        List<DataMainRoms> list = VmListManager.getAllVm(getBranchPath(folderId));
        if (list != null && !list.isEmpty()) {
            for (int i = 0; i < list.size(); i++) {
                add(MAIN_BRANCH, list.get(i));
            }
        }

        FileUtils.delete(getBranchPath(folderId));
        return delete(branch, folderId);
    }

    public static String getBranchPath() {
        return getBranchPath(null);
    }

    public static String getBranchPath(String branchName) {
        return AppConfig.vmTree + (branchName != null && !branchName.isEmpty() ? branchName : MAIN_BRANCH) + ".json";
    }

    public static ArrayList<DataMainRoms> getList(String branch) {
        if (!FileUtils.isFileExists(getBranchPath(branch))) {
            if (!FileUtils.writeToFile(AppConfig.vmTree, branch + ".json", "[]"))
                return null;
        }

        String vmJsonListContent = FileUtils.readAFile(getBranchPath(branch));
        if (!JSONUtils.isValidFromString(vmJsonListContent)) return new ArrayList<>();
        return new Gson().fromJson(vmJsonListContent, new TypeToken<ArrayList<DataMainRoms>>() {
        }.getType());
    }

    public static ArrayList<DataMainRoms> getSortedList(Context context, String branch) {
        return sort(context, getList(branch));
    }

    public static ArrayList<DataMainRoms> getSortedList(Context context, ArrayList<DataMainRoms> list) {
        return sort(context, list);
    }

    public static ArrayList<DataMainRoms> sort(Context context, ArrayList<DataMainRoms> list) {
        if (list == null) return null;
        if (list.isEmpty()) return list;

        if (SettingsData.sort(context) == AppConfig.SORT_BY_NAME) {
            Collections.sort(list, (o1, o2) -> {
                if (o1.itemName == null && o2.itemName == null) return 0;
                if (o1.itemName == null) return 1;
                if (o2.itemName == null) return -1;

                return o1.itemName.compareToIgnoreCase(o2.itemName);
            });
        }

        Collections.sort(list, (o1, o2) -> {
            if (o1 == null && o2 == null) return 0;
            if (o1 == null) return 1;
            if (o2 == null) return -1;
            if (o1.pin && !o2.pin) return -1;
            if (!o1.pin && o2.pin) return 1;
            if (o1.isFolder && !o2.isFolder) return -1;
            if (!o1.isFolder && o2.isFolder) return 1;

            return 0;
        });

        return list;
    }

    public static int getPinedItemCount(String branch) {
        int count = 0;
        List<DataMainRoms> list = getList(branch);
        if (list == null || list.isEmpty()) return 0;
        for (DataMainRoms item : list) {
            if (item.pin) count++;
        }
        return count;
    }

    public static int findPosition(ArrayList<DataMainRoms> list, String vmId) {
        if (list == null || list.isEmpty()) return -1;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).vmID.equals(vmId)) {
                return i;
            }
        }

        return -1;
    }

    public static boolean canMoveUp(Context context, String branch, String vmId) {
        if (SettingsData.sort(context) != AppConfig.SORT_BY_LATEST) return false;

        ArrayList<DataMainRoms> list = getSortedList(context, branch);
        if (list == null || list.isEmpty()) return false;
        int position = findPosition(list, vmId);
        return position > 0 && (list.get(position).pin == list.get(position - 1).pin) && (list.get(position).isFolder == list.get(position - 1).isFolder);
    }

    public static boolean canMoveDown(Context context, String branch, String vmId) {
        if (SettingsData.sort(context) != AppConfig.SORT_BY_LATEST) return false;

        ArrayList<DataMainRoms> list = getSortedList(context, branch);
        if (list == null || list.isEmpty()) return false;
        int position = findPosition(list, vmId);
        return position < list.size() - 1 && (list.get(position).pin == list.get(position + 1).pin) && (list.get(position).isFolder == list.get(position + 1).isFolder);
    }

    public static boolean moveUp(Context context, String branch, String vmId) {
        if (!canMoveUp(context, branch, vmId)) return false;

        ArrayList<DataMainRoms> list = getList(branch);
        if (list == null || list.isEmpty()) return false;

        int position = findPosition(list, vmId);
        if (position < 0) return false;

        ArrayList<DataMainRoms> sortedList = getSortedList(context, list);
        if (sortedList == null || sortedList.isEmpty()) return false;
        int positionInSortedList = findPosition(sortedList, vmId);
        if (positionInSortedList < 0) return false;

        int newPosition = position;
        DataMainRoms dataItem = list.get(position);
        while (!VmListManager.isSameVmConfig(sortedList.get(positionInSortedList - 1), dataItem)) {
            newPosition--;

            if (newPosition < 0) return false;

            DataMainRoms item = list.get(position);
            list.remove(position);
            list.add(newPosition, item);

            sortedList = getSortedList(context, list);
        }

        return FileUtils.writeToFile(AppConfig.vmTree, branch + ".json", new Gson().toJson(list));
    }

    public static boolean moveDown(Context context, String branch, String vmId) {
        if (!canMoveDown(context, branch, vmId)) return false;

        ArrayList<DataMainRoms> list = getList(branch);
        if (list == null || list.isEmpty()) return false;

        int position = findPosition(list, vmId);
        if (position < 0) return false;

        ArrayList<DataMainRoms> sortedList = getSortedList(context, list);
        if (sortedList == null || sortedList.isEmpty()) return false;
        int positionInSortedList = findPosition(sortedList, vmId);
        if (positionInSortedList < 0) return false;

        int newPosition = position;
        DataMainRoms dataItem = list.get(position);
        while (!VmListManager.isSameVmConfig(sortedList.get(positionInSortedList + 1), dataItem)) {
            newPosition++;

            if (newPosition > list.size() - 1) return false;

            DataMainRoms item = list.get(position);
            list.remove(position);
            list.add(newPosition, item);

            sortedList = getSortedList(context, list);
        }

        return FileUtils.writeToFile(AppConfig.vmTree, branch + ".json", new Gson().toJson(list));
    }
}
