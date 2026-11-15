package hey.bread.vm.manager;

import android.app.Activity;
import android.content.Context;
import android.net.Uri;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonParser;

import hey.bread.qemu.Config;
import hey.bread.qemu.utils.QmpClient;
import hey.bread.vm.AppConfig;
import hey.bread.vm.R;
import hey.bread.vm.VMManager;
import hey.bread.vm.main.core.MainConfigs;
import hey.bread.vm.main.vms.DataMainRoms;
import hey.bread.vm.manager.database.DatabaseCenter;
import hey.bread.vm.manager.database.VmTree;
import hey.bread.vm.manager.qmp.QmpSender;
import hey.bread.vm.utils.DialogUtils;
import hey.bread.vm.utils.FileUtils;
import hey.bread.vm.utils.ImageUtils;
import hey.bread.vm.utils.JSONUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class VmActions {
    public static void showPowerOptions(Activity activity) {
        DialogUtils.threeDialog(activity, activity.getString(R.string.power), activity.getString(R.string.shutdown_or_reset_content), activity.getString(R.string.shutdown), activity.getString(R.string.reset), activity.getString(R.string.power), true, R.drawable.power_settings_new_24px, true,
                QmpSender::quickShutdown, QmpSender::quickReset, VmActions::pressPowerButton, null);
    }

    public static void pressPowerButton() {
        new Thread(() -> QmpClient.sendCommand("{ \"execute\": \"system_powerdown\" }")).start();
    }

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
}
