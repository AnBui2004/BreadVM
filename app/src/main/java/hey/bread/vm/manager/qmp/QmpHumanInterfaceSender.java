package hey.bread.vm.manager.qmp;

import static java.lang.Thread.sleep;

import android.util.Log;

import hey.bread.qemu.utils.QmpClient;

public class QmpHumanInterfaceSender {
    static final String TAG = "QmpHumanInterfaceSender";

    public static void sendLeftMouseKey(String vmId) {
        pressAKey(vmId, "left");
    }

    public static void sendRightMouseKey(String vmId) {
        pressAKey(vmId, "right");
    }

    public static void sendMiddleMouseKey(String vmId) {
        pressAKey(vmId, "middle");
    }

    public static void sendSuperKey(String vmId) {
        keyDown(vmId, "KEY_LEFTMETA");
    }

    public static void sendHoldSuperKey(String vmId) {
        keyDown(vmId, "KEY_LEFTMETA");
    }

    public static void sendReleaseSuperKey(String vmId) {
        keyUp(vmId, "KEY_LEFTMETA");
    }

    public static void pressAKey(String vmId, String key) {
        new Thread(() -> {
            try {
                keyDown(vmId, key);
                sleep(50);
                keyUp(vmId, key);
            } catch (InterruptedException e) {
                Log.d(TAG, "pressAKey: " + e.getMessage());
            }
        }).start();
    }

    public static void keyDown(String vmId, String key) {
        QmpClient.sendCommand(vmId, sendKeyCommand(key, true));
    }

    public static void keyUp(String vmId, String key) {
        QmpClient.sendCommand(vmId, sendKeyCommand(key, false));
    }

    public static String sendKeyCommand(String key, Boolean isDown) {
        return "{" +
                "  \"execute\": \"input-send-event\"," +
                "  \"arguments\": {" +
                "    \"events\": [" +
                "      {" +
                "        \"type\": \"btn\"," +
                "        \"data\": {" +
                "          \"button\": \"" + key + "\"," +
                "          \"down\": " + (isDown ? "true" : "false") +
                "        }" +
                "      }" +
                "    ]" +
                "  }" +
                "}";
    }
}
