package hey.bread.vm.manager.vnc;

import static java.lang.Thread.sleep;

import android.util.Log;

import hey.bread.qemu.utils.QmpClient;
import hey.bread.vm.manager.qmp.QmpSender;

public class VNCPasswordManager {
    static final String TAG = "VNCPasswordManager";

    public static void setVNCPasswordWithDelay(String vmId, String _password) {
        new Thread(() -> {
            try {
                sleep(1000);
                setVNCPassword(vmId, _password);
            } catch (InterruptedException e) {
                Log.d(TAG, "setVNCPasswordWithDelay: " + e.getMessage());
            }
        }).start();
    }

    public static void setVNCPassword(String vmId, String _password) {
        String _result = QmpClient.sendCommand(vmId, changeVNCPasswordQMPCommand(_password));
        if (QmpSender.isSuccess(_result)) {
            Log.d(TAG, "setVNCPassword: Success");
        } else {
            Log.d(TAG, "setVNCPassword: Failed");
        }
    }

    public static String changeVNCPasswordQMPCommand(String _password) {
        return "{ \"execute\": \"change-vnc-password\", \"arguments\": { \"password\": \"" + _password + "\" } }";
    }
}
