package hey.bread.vm.manager.qmp;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import hey.bread.qemu.utils.QmpClient;
import hey.bread.vm.R;
import hey.bread.vm.BreadVmApplication;
import hey.bread.vm.manager.VmFileManager;
import hey.bread.vm.utils.DialogUtils;

import java.io.StringReader;

public class QmpSender {
    public static final String TAG = "QmpSender";

    public static final String SEND_FAILED_MESSAGE = "The command was sent but failed. Please try again later.\r\n";

    public static final String DEFAULT_OPTICAL_DISC_1_ID = "optical-drive0";
    public static final String DEFAULT_OPTICAL_DISC_2_ID = "optical-drive1";
    public static final String DEFAULT_FLOPPY_DISK_0_ID = "floppy0";
    public static final String DEFAULT_FLOPPY_DISK_1_ID = "floppy1";
    public static final String DEFAULT_MEMORY_CARD_ID = "sd0";

    public static boolean isShowErrorDialog = true;

    public static String send(String vmId, String command) {
        JsonObject arguments = new JsonObject();
        arguments.addProperty("command-line", command);

        JsonObject payload = new JsonObject();
        payload.addProperty("execute", "human-monitor-command");
        payload.add("arguments", arguments);

        return getResult(QmpClient.sendCommand(vmId, payload.toString()));
    }

    public static String sendRawJson(String vmId, String jsonRaw, boolean isGetJsonRaw) {
        String reponse = QmpClient.sendCommand(vmId, jsonRaw);
        return isGetJsonRaw ? reponse : getResult(reponse);
    }

    public static String getResult(String response) {
        try {
            String result = "";

            JsonReader reader = new JsonReader(new StringReader(response));
            reader.setStrictness(Strictness.LENIENT);

            while (reader.peek() != JsonToken.END_DOCUMENT) {
                JsonObject obj = JsonParser.parseReader(reader).getAsJsonObject();

                if (obj.has("return")) {
                    JsonElement returnVal = obj.get("return");
                    result = returnVal.isJsonPrimitive()
                            ? returnVal.getAsString()
                            : returnVal.toString();
                }

                if (obj.has("error")) {
                    result = obj.getAsJsonObject("error")
                            .get("desc").getAsString();
                }
            }

            Log.d(TAG, "getResult: " + result);
            return result;
        } catch (Exception e) {
            Log.d(TAG, "getResult: " + response, e);
            return SEND_FAILED_MESSAGE;
        }
    }

    public static boolean isSuccess(String response) {
        return response.trim().isEmpty() || response.equals("{}");
    }

    public static boolean isDeviceNotFound(String response) {
        return response.trim().startsWith("Error: Device '") && response.trim().endsWith("not found");
    }

    public static void quickShutdown(String vmId) {
        new Thread(() -> shutdown(vmId)).start();
    }

    public static String shutdown(String vmId) {
        return send(vmId, "quit");
    }

    public static void quickReset(String vmId) {
        new Thread(() -> reset(vmId)).start();
    }

    public static String reset(String vmId) {
        return send(vmId, "system_reset");
    }

    public static String powerDown(String vmId) {
        return send(vmId, "system_powerdown");
    }

    public static void quickPowerDown(String vmId) {
        new Thread(() -> powerDown(vmId)).start();
    }

    public static void quickPause(String vmId) {
        new Thread(() -> pause(vmId)).start();
    }

    public static String pause(String vmId) {
        return send(vmId, "stop");
    }

    public static void quickResume(String vmId) {
        new Thread(() -> resume(vmId)).start();
    }

    public static String resume(String vmId) {
        return send(vmId, "cont");
    }

    public static void quickMigrate(String vmId) {
        new Thread(() -> migrate(vmId)).start();
    }

    public static String migrate(String vmId) {
        return send(vmId, "migrate \"exec:cat > " + VmFileManager.getSnapshotBin(vmId) + "\"");
    }

    public static boolean takeScreenshot(String vmId) {
        return isSuccess(send(vmId, "screendump " + VmFileManager.getScreenshotPpm(BreadVmApplication.getContext(), vmId)));
    }

    public static String getAllDevice(String vmId) {
        return send(vmId, "info block").trim();
    }

    public static String changeOpticalDisc(Context context, String vmId, String filePath, String infoBlock) {
        String device = infoBlock.trim().isEmpty() ? getAllDevice(vmId) : infoBlock;

        if (device.contains(DEFAULT_OPTICAL_DISC_2_ID)) {
            return changeOpticalDisc2(context, vmId, filePath);
        } else if (device.contains(DEFAULT_OPTICAL_DISC_1_ID)) {
            return changeOpticalDisc1(context, vmId, filePath);
        }

        return "";
    }

    public static String ejectOpticalDisc(Context context, String vmId, String infoBlock) {
        String device = infoBlock.trim().isEmpty() ? getAllDevice(vmId) : infoBlock;

        if (device.contains(DEFAULT_OPTICAL_DISC_2_ID)) {
            return ejectOpticalDisc2(context, vmId);
        } else if (device.contains(DEFAULT_OPTICAL_DISC_1_ID)) {
            return ejectOpticalDisc1(context, vmId);
        }

        return "";
    }

    public static String changeOpticalDisc1(Context context, String vmId, String filePath) {
        if (context == null) {
            return changeDevice(vmId, DEFAULT_OPTICAL_DISC_1_ID, filePath);
        } else {
            quickChangeDevice(context, vmId, DEFAULT_OPTICAL_DISC_1_ID, filePath);
        }
        return "";
    }

    public static String ejectOpticalDisc1(Context context, String vmId) {
        if (context == null) {
            return ejectDevice(vmId, DEFAULT_OPTICAL_DISC_1_ID);
        } else {
            quickEjectDevice(context, vmId, DEFAULT_OPTICAL_DISC_1_ID);
        }
        return "";
    }

    public static String changeOpticalDisc2(Context context, String vmId, String filePath) {
        if (context == null) {
            return changeDevice(vmId, DEFAULT_OPTICAL_DISC_2_ID, filePath);
        } else {
            quickChangeDevice(context, vmId, DEFAULT_OPTICAL_DISC_2_ID, filePath);
        }
        return "";
    }

    public static String ejectOpticalDisc2(Context context, String vmId) {
        if (context == null) {
            return ejectDevice(vmId, DEFAULT_OPTICAL_DISC_2_ID);
        } else {
            quickEjectDevice(context, vmId, DEFAULT_OPTICAL_DISC_2_ID);
        }
        return "";
    }

    public static String changeDynamicOpticalDisc(Context context, String vmId, String filePath, String infoBlock) {
        String device = infoBlock.trim().isEmpty() ? getAllDevice(vmId) : infoBlock;
        return changeOpticalDisc(context, vmId, filePath, device);
    }

    public static String ejectDynamicOpticalDisc(Context context, String vmId, String infoBlock) {
        String device = infoBlock.trim().isEmpty() ? getAllDevice(vmId) : infoBlock;
        return ejectOpticalDisc(context, vmId, device);
    }

    public static String changeFloppyDiskA(Context context, String vmId, String filePath) {
        if (context == null) {
            return changeDevice(vmId, DEFAULT_FLOPPY_DISK_0_ID, filePath);
        } else {
            quickChangeDevice(context, vmId, DEFAULT_FLOPPY_DISK_0_ID, filePath);
        }
        return "";
    }

    public static String ejectFloppyDiskA(Context context, String vmId) {
        if (context == null) {
            return ejectDevice(vmId, DEFAULT_FLOPPY_DISK_0_ID);
        } else {
            quickEjectDevice(context, vmId, DEFAULT_FLOPPY_DISK_0_ID);
        }
        return "";
    }

    public static String changeFloppyDiskB(Context context, String vmId, String filePath) {
        if (context == null) {
            return changeDevice(vmId, DEFAULT_FLOPPY_DISK_1_ID, filePath);
        } else {
            quickChangeDevice(context, vmId, DEFAULT_FLOPPY_DISK_1_ID, filePath);
        }
        return "";
    }

    public static String ejectFloppyDiskB(Context context, String vmId) {
        if (context == null) {
            return ejectDevice(vmId, DEFAULT_FLOPPY_DISK_1_ID);
        } else {
            quickEjectDevice(context, vmId, DEFAULT_FLOPPY_DISK_1_ID);
        }
        return "";
    }

    public static String changeMemoryCard(Context context, String vmId, String filePath) {
        if (context == null) {
            return changeDevice(vmId, DEFAULT_MEMORY_CARD_ID, filePath);
        } else {
            quickChangeDevice(context, vmId, DEFAULT_MEMORY_CARD_ID, filePath);
        }
        return "";
    }

    public static String ejectMemoryCard(Context context, String vmId) {
        if (context == null) {
            return ejectDevice(vmId, DEFAULT_MEMORY_CARD_ID);
        } else {
            quickEjectDevice(context, vmId, DEFAULT_MEMORY_CARD_ID);
        }
        return "";
    }

    public static void quickChangeDevice(Context context, String vmId, String deviceId, String filePath) {
        new Thread(() -> {
            String response = changeDevice(vmId, deviceId, filePath);

            if (context == null) return;

            new Handler(Looper.getMainLooper()).post(() -> {
                if (isSuccess(response)) {
                    Toast.makeText(context.getApplicationContext(), context.getString(R.string.changed), Toast.LENGTH_SHORT).show();
                } else {
                    if (!isShowErrorDialog) return;

                    String message = context.getString(R.string.change_failed);
                    if (response.contains("is not removable")) {
                        message = context.getString(R.string.this_is_not_a_removable_device);
                    } else if (response.contains("is locked")) {
                        message = context.getString(R.string.locked_and_cannot_be_ejected_content);
                    }
                    DialogUtils.oopsDialog(context, message);
                }
            });
        }).start();
    }

    public static String changeDevice(String vmId, String deviceId, String filePath) {
        if (filePath.trim().isEmpty()) return ejectDevice(vmId, deviceId);

        return send(vmId, "change " + deviceId + " \"" + filePath + "\"");
    }

    public static void quickEjectDevice(Context context, String vmId, String deviceId) {
        new Thread(() -> {
            String response = ejectDevice(vmId, deviceId);

            if (context == null) return;

            new Handler(Looper.getMainLooper()).post(() -> {
                if (isSuccess(response)) {
                    Toast.makeText(context.getApplicationContext(), context.getString(R.string.ejected), Toast.LENGTH_SHORT).show();
                } else {
                    if (!isShowErrorDialog) return;

                    String message = context.getString(R.string.eject_failed);
                    if (response.contains("is not removable")) {
                        message = context.getString(R.string.this_is_not_a_removable_device);
                    } else if (response.contains("is locked")) {
                        message = context.getString(R.string.locked_and_cannot_be_ejected_content);
                    }
                    DialogUtils.oopsDialog(context, message);
                }
            });
        }).start();
    }

    public static String ejectDevice(String vmId, String deviceId) {
        return send(vmId, "eject " + deviceId);
    }
}
