package hey.bread.vm.manager.device.virtual;

import android.content.Context;

import com.anbui.elephant.utils.IOFileUtils;

import hey.bread.vm.manager.QemuManager;
import hey.bread.vm.manager.VmFileManager;
import hey.bread.vm.setupwizard.SetupFeatureCore;
import com.anbui.elephant.proot.ProotRunner;

import java.io.File;

public class WifiCardEmulatorManager {
    private static final String TAG = "WifiCardEmulatorManager";

    public static boolean setup(Context context, String vmId) {
        if (!QemuManager.isSupportAcpiTable(context)) return false;

        File vmTemp = new File(VmFileManager.getTempPath(context, vmId));

        try {
            String wifiAsl = SetupFeatureCore.readTextFromAssets(context, "asl/wifi.asl");

            IOFileUtils.writeString(vmTemp.getAbsolutePath(), "wifi.asl", wifiAsl);

            if (IOFileUtils.exists(VmFileManager.getTempPath(context, vmId, "wifi.asl"))) {
                String respond = new ProotRunner(context).executeOnThisThread("cd '" + vmTemp.getAbsolutePath() + "' && iasl wifi.asl && echo Compiled");
                //Log.d(TAG, respond);
                return respond.contains("Compiled");
            } else {
                return false;
            }
        } catch (Exception e) {
            //Log.d(TAG, "Error: \n", e);
            return false;
        }
    }
}
