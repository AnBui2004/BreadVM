package hey.bread.vm.manager;

import android.content.Context;
import android.net.Uri;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonParser;

import hey.bread.qemu.Config;
import hey.bread.vm.AppConfig;
import hey.bread.vm.VMManager;
import hey.bread.vm.main.core.MainConfigs;
import hey.bread.vm.main.vms.DataMainRoms;
import hey.bread.vm.manager.database.DatabaseCenter;
import hey.bread.vm.manager.database.VmTree;
import hey.bread.vm.manager.qmp.QmpSender;
import hey.bread.vm.utils.FileUtils;
import hey.bread.vm.utils.ImageUtils;
import hey.bread.vm.utils.JSONUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class VmActions {
    public static boolean takeScreenshot(Context context, boolean isSaveToGallery) {
        boolean isSaved = QmpSender.takeScreenshot();
        if (isSaved) {
            try {
                if (isSaveToGallery) {
                    Uri imageFile = ImageUtils.saveToGallery(
                            context,
                            ImageUtils.ppmToBitmap(new File(VmFileManager.findScreenshotPpm(context, Config.vmID))),
                            String.valueOf(System.currentTimeMillis())
                    );

                    FileUtils.copy(context, imageFile, VmFileManager.getScreenshotPng(Config.vmID));
                } else {
                    ImageUtils.saveBitmapToPNGFile(
                            ImageUtils.ppmToBitmap(new File(VmFileManager.findScreenshotPpm(context, Config.vmID))),
                            VmFileManager.getPath(Config.vmID),
                            "screenshot.png"
                    );
                }

                if (FileUtils.exists(VmFileManager.getThumbnail(Config.vmID)))
                    MainConfigs.refreshVmIds.add(Config.vmID);
            } catch (Exception e) {
                isSaved = false;
            }
        }

        VmFileManager.removeScreenshotPpm(context, Config.vmID);

        return isSaved;
    }

    public static boolean clone(DataMainRoms vmConfig) {
        String mainVMFolder = VmFileManager.getPath(vmConfig.id);
        File[] files = new File(mainVMFolder).listFiles();

        if (files == null) return false;

        String newId = VMManager.idGenerator();
        while (FileUtils.exists(VmFileManager.quickGetPath(newId))) {
            newId = VMManager.idGenerator();
        }

        String newVMFolder = VmFileManager.getPath(newId);
        if (!FileUtils.createDirectory(newVMFolder))
            return false;

        boolean isCopied = true;
        for (File file : files) {
            if (!FileUtils.copyFile(file.getAbsolutePath(), newVMFolder))
                isCopied = false;
        }

        if (!isCopied) return false;

        vmConfig.id = newId;
        vmConfig.hd0 = vmConfig.hd0.replace(mainVMFolder, newVMFolder);
        vmConfig.hd1 = vmConfig.hd1.replace(mainVMFolder, newVMFolder);
        vmConfig.cdrom0 = vmConfig.cdrom0.replace(mainVMFolder, newVMFolder);
        vmConfig.cdrom1 = vmConfig.cdrom1.replace(mainVMFolder, newVMFolder);
        vmConfig.fda = vmConfig.fda.replace(mainVMFolder, newVMFolder);
        vmConfig.fdb = vmConfig.fdb.replace(mainVMFolder, newVMFolder);
        vmConfig.extra = vmConfig.extra.replace(mainVMFolder, newVMFolder);

        if (DatabaseCenter.add(vmConfig)) {
            return true;
        } else {
            FileUtils.delete(newVMFolder);
            return false;
        }
    }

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
