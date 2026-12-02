package hey.bread.vm.manager;

import android.app.Activity;
import android.content.Context;
import android.net.Uri;

import com.anbui.elephant.database.DataCoordinationCenter;
import com.anbui.elephant.dialog.AlertDialog;
import com.anbui.elephant.utils.IOFileUtils;
import com.anbui.elephant.utils.ImageUtils;

import hey.bread.qemu.Config;
import hey.bread.qemu.utils.QmpClient;
import hey.bread.vm.R;
import hey.bread.vm.main.core.MainConfigs;
import com.anbui.elephant.database.bread.DataItem;
import hey.bread.vm.manager.database.DatabaseCenter;
import hey.bread.vm.manager.qmp.QmpSender;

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

    public static boolean clone(String branch, DataItem vmConfig) {
        String mainVMFolder = VmFileManager.getPath(vmConfig.getId());
        File[] files = new File(mainVMFolder).listFiles();

        if (files == null) return false;

        String newId = DatabaseCenter.generateId();

        String newVMFolder = VmFileManager.getPath(newId);
        if (!IOFileUtils.makeDirectory(newVMFolder))
            return false;

        boolean isCopied = true;
        for (File file : files) {
            if (!IOFileUtils.copyFile(file.getAbsolutePath(), newVMFolder))
                isCopied = false;
        }

        if (!isCopied) return false;

        vmConfig.setId(newId);
        vmConfig.setHd0(vmConfig.getHd0().replace(mainVMFolder, newVMFolder));
        vmConfig.setHd1(vmConfig.getHd1().replace(mainVMFolder, newVMFolder));
        vmConfig.setCdrom0(vmConfig.getCdrom0().replace(mainVMFolder, newVMFolder));
        vmConfig.setCdrom1(vmConfig.getCdrom1().replace(mainVMFolder, newVMFolder));
        vmConfig.setFda(vmConfig.getFda().replace(mainVMFolder, newVMFolder));
        vmConfig.setFdb(vmConfig.getFdb().replace(mainVMFolder, newVMFolder));
        vmConfig.setExtra(vmConfig.getExtra().replace(mainVMFolder, newVMFolder));

        if (DataCoordinationCenter.add(branch, vmConfig)) {
            return true;
        } else {
            IOFileUtils.delete(newVMFolder);
            return false;
        }
    }
}
