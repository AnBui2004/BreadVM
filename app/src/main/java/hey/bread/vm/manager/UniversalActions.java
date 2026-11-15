package hey.bread.vm.manager;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonParser;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import hey.bread.vm.AppConfig;
import hey.bread.vm.manager.database.VmTree;
import hey.bread.vm.utils.FileUtils;
import hey.bread.vm.utils.JSONUtils;

public class UniversalActions {
    public static int restoreAll() {
        if (!JSONUtils.isValidVmList()) return 0;

        String tempDatabaseRaw = FileUtils.read(AppConfig.romsdatajson);
        if (tempDatabaseRaw == null || !JSONUtils.isValidVmList(tempDatabaseRaw)) return 0;
        JsonArray arr = JsonParser.parseString(tempDatabaseRaw).getAsJsonArray();

        tempDatabaseRaw = FileUtils.read(VmTree.getBranchPath());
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
            if (VmFileManager.isHidden(f.getName()) && FileUtils.exists(VmFileManager.getConfigFile(f.getName()))) {
                String vmConfig = FileUtils.read(VmFileManager.getConfigFile(f.getName()));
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

        FileUtils.writeString(AppConfig.romsdatajson, finalvmList);
        FileUtils.writeString(VmTree.getBranchPath(), mainBranchList);
        return restoredVms.size();
    }

    public static int cleanUp() {
        int cleared = 0;
        File[] vmFolders = new File(AppConfig.vmFolder).listFiles();
        if (vmFolders == null) return 0;
        for (File f : vmFolders) {
            if (!VmFileManager.isInUse(f.getName())) {
                if (VmFileManager.isHidden(f.getName())) {
                    FileUtils.delete(new File(f.getAbsolutePath()));
                    cleared++;
                } else if (!FileUtils.exists(VmFileManager.getConfigFile(f.getName()))) {
                    FileUtils.moveToFolder(f.getAbsolutePath(), AppConfig.recyclebin);
                    cleared++;
                }
            }
        }
        return cleared;
    }

    public static int moveAllBrokenToRecycleBin() {
        if (!FileUtils.exists(AppConfig.vmFolder)) return 0;
        int moved = 0;
        FileUtils.createDirectory(AppConfig.recyclebin);
        String vmList = FileUtils.read(AppConfig.romsdatajson);
        if (vmList != null && !vmList.isEmpty()) {
            File[] vmFolders = new File(AppConfig.vmFolder).listFiles();
            if (vmFolders == null) return 0;
            for (File f : vmFolders) {
                // If it is not in VM list, is not a hidden VM and the VM's config data is valid.
                if (!vmList.contains(f.getName()) && !(VmFileManager.isHidden(f.getName()) && JSONUtils.isValidFromFile(VmFileManager.getConfigFile(f.getName())))) {
                    FileUtils.moveToFolder(f.getAbsolutePath(), AppConfig.recyclebin);
                    moved++;
                }
            }
        }
        return moved;
    }
}
