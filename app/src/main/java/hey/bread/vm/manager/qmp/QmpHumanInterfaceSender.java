package hey.bread.vm.manager.qmp;

import static java.lang.Thread.sleep;

import android.util.Log;

import hey.bread.qemu.utils.QmpClient;

public class QmpHumanInterfaceSender {
    static final String TAG = "QmpHumanInterfaceSender";

    public static void sendLeftMouseKey() {
        pressAKey("left");
    }

    public static void sendRightMouseKey() {
        pressAKey("right");
    }

    public static void sendMiddleMouseKey() {
        pressAKey("middle");
    }

    public static void sendSuperKey() {
        keyDown("KEY_LEFTMETA");
    }

    public static void sendHoldSuperKey() {
        keyDown("KEY_LEFTMETA");
    }

    public static void sendReleaseSuperKey() {
        keyUp("KEY_LEFTMETA");
    }

    public static void pressAKey(String key) {
        new Thread(() -> {
            try {
                keyDown(key);
                sleep(50);
                keyUp(key);
            } catch (InterruptedException e) {
                Log.d(TAG, "pressAKey: " + e.getMessage());
            }
        }).start();
    }

    public static void keyDown(String key) {
        QmpClient.sendCommand(sendKeyCommand(key, true));
    }

    public static void keyUp(String key) {
        QmpClient.sendCommand(sendKeyCommand(key, false));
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
