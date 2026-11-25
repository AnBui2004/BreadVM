package hey.bread.vm.manager;

import android.app.Activity;
import android.content.Context;
import android.net.Uri;

import com.anbui.elephant.dialog.AlertDialog;
import com.anbui.elephant.utils.IOFileUtils;
import com.anbui.elephant.utils.ImageUtils;

import hey.bread.qemu.Config;
import hey.bread.qemu.utils.QmpClient;
import hey.bread.vm.R;
import hey.bread.vm.main.core.MainConfigs;
import hey.bread.vm.main.vms.DataMainRoms;
import hey.bread.vm.manager.database.DatabaseCenter;
import hey.bread.vm.manager.database.IdManager;
import hey.bread.vm.manager.qmp.QmpSender;
import hey.bread.vm.utils.DialogUtils;

import java.io.File;

public class VmActions {
    public static void showPowerOptions(Activity activity) {
        new AlertDialog()
                .setIcon(R.drawable.power_settings_new_24px)
                .setTitle(R.string.power)
                .setMessage(R.string.shutdown_or_reset_content)
                .setOnPositiveButtonClicked(R.string.shutdown, QmpSender::quickShutdown)
                .setOnNegativeButtonClicked(R.string.reset, QmpSender::quickReset)
                .setOnNeutralButtonClicked(R.string.power, VmActions::pressPowerButton)
                .setEqualButtons(true)
                .setNegativeBehavior(true)
                .showDialog(activity);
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

                    IOFileUtils.copy(context, imageFile, VmFileManager.getScreenshotPng(Config.vmID));
                } else {
                    ImageUtils.saveBitmapToPNGFile(
                            ImageUtils.ppmToBitmap(new File(VmFileManager.findScreenshotPpm(context, Config.vmID))),
                            VmFileManager.getPath(Config.vmID),
                            "screenshot.png"
                    );
                }

                if (IOFileUtils.exists(VmFileManager.getThumbnail(Config.vmID)))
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

        String newId = IdManager.generateVmId();
        while (IOFileUtils.exists(VmFileManager.quickGetPath(newId))) {
            newId = IdManager.generateVmId();
        }

        String newVMFolder = VmFileManager.getPath(newId);
        if (!IOFileUtils.makeDirectory(newVMFolder))
            return false;

        boolean isCopied = true;
        for (File file : files) {
            if (!IOFileUtils.copyFile(file.getAbsolutePath(), newVMFolder))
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
            IOFileUtils.delete(newVMFolder);
            return false;
        }
    }
}
