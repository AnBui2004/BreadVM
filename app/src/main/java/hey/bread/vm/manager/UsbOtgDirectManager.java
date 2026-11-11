package hey.bread.vm.manager;

import android.app.Activity;
import android.content.Context;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbDeviceConnection;
import android.hardware.usb.UsbManager;
import android.util.Log;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.FileDescriptor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.concurrent.atomic.AtomicInteger;

import hey.bread.qemu.Config;
import hey.bread.qemu.utils.QmpClient;
import hey.bread.vm.R;
import hey.bread.vm.manager.memory.RunManager;
import hey.bread.vm.usb.UsbHelper;
import hey.bread.vm.usb.UsbKeeper;
import hey.bread.vm.utils.DialogUtils;
import hey.bread.vm.utils.FileUtils;
import hey.bread.vm.utils.UniversalPickerDialog;

public class UsbOtgDirectManager {
    static final String TAG = "UsbOtgDirectManager";

    public static final String DEFAULT_DEVICE_ID = "usb-otg-device-";
    public static final String DEFAULT_CONTROLLER_ID = "usb-otg-hub";
    public static final String DEFAULT_BUS = "0";

    private static final AtomicInteger usbOtgDirectCount = new AtomicInteger(0);

    public static void pick(Activity activity) {
        if (!ParamManager.hasUsb(RunManager.getCommand(Config.vmID))) {
            DialogUtils.oopsDialog(activity, activity.getString(R.string.this_vm_does_not_have_a_usb_controller_available_please_edit_the_vm_and_add_one));
            return;
        }

        UsbManager usbManager = (UsbManager) activity.getSystemService(Context.USB_SERVICE);
        HashMap<String, UsbDevice> deviceList = usbManager.getDeviceList();

        if (deviceList == null || deviceList.isEmpty()) {
            DialogUtils.oopsDialog(activity, activity.getString(R.string.no_devices_are_available));
            return;
        }

        final int[] completedCount = new int[1];
        ArrayList<PickItemData> grantedList = new ArrayList<>();

        for (UsbDevice device : deviceList.values()) {
            UsbHelper helper = new UsbHelper(activity);
            helper.requestPermission(device, new UsbHelper.UsbFdCallback() {
                @Override
                public void onGranted(UsbDevice device, UsbDeviceConnection connection, int fd) {
                    String deviceName = device.getProductName();
                    if (deviceName == null) deviceName = device.getManufacturerName();
                    if (deviceName == null) deviceName = device.getDeviceName();

                    PickItemData pickData = new PickItemData();
                    pickData.deviceName = deviceName;
                    pickData.device = device;
                    pickData.connection = connection;

                    grantedList.add(pickData);
                    completedCount[0]++;

                    if (completedCount[0] == deviceList.size()) {
                        showPickDialog(activity, grantedList);
                    }
                }

                @Override
                public void onDenied(UsbDevice device) {
                    completedCount[0]++;

                    if (completedCount[0] == deviceList.size()) {
                        showPickDialog(activity, grantedList);
                    }
                }
            });
        }
    }

    public static void showPickDialog(Activity activity, ArrayList<PickItemData> connectionList) {
        if (connectionList.size() == 1) {
            UsbKeeper.hold(Config.vmID, connectionList.get(0).connection);

            if (UsbOtgDirectManager.plugIn(connectionList.get(0).connection)) {
                Toast.makeText(activity, activity.getString(R.string.has_been_plugged_in, connectionList.get(0).deviceName), Toast.LENGTH_SHORT).show();
            } else {
                DialogUtils.oneDialog(activity, activity.getString(R.string.something_went_wrong), activity.getString(R.string.usb_otg_plug_failed_tips), R.drawable.error_96px);
            }

            return;
        }

        ArrayList<HashMap<String, Object>> list = new ArrayList<>();

        for (int i = 0; i < connectionList.size(); i++) {
            UniversalPickerDialog.putToList(list, connectionList.get(i).deviceName, "");
        }

        UniversalPickerDialog.show(activity, list, -1, (position, name, value) -> {
            UsbKeeper.hold(Config.vmID, connectionList.get(position).connection);

            if (UsbOtgDirectManager.plugIn(connectionList.get(position).connection)) {
                Toast.makeText(activity, activity.getString(R.string.has_been_plugged_in, name), Toast.LENGTH_SHORT).show();
            } else {
                DialogUtils.oneDialog(activity, activity.getString(R.string.something_went_wrong), activity.getString(R.string.usb_otg_plug_failed_tips), R.drawable.error_96px);
            }

        }, activity.getString(R.string.devices));
    }

    public static boolean plugIn(UsbDeviceConnection connection) {
        int usbFd = connection.getFileDescriptor();
        if (usbFd < 0) {
            return false;
        }

        try {
            FileDescriptor fileDescriptor = new FileDescriptor();
            Field field = FileDescriptor.class.getDeclaredField("descriptor");
            field.setAccessible(true);
            field.setInt(fileDescriptor, usbFd);

            String reponse = QmpClient.sendCommand("{\"execute\":\"add-fd\",\"arguments\":{}}", fileDescriptor);
            Log.d(TAG, "plugIn: " + reponse);


            int qemuFd = new JSONObject(reponse)
                    .getJSONObject("return")
                    .getInt("fd");

            reponse = QmpSender.sendRawJson("{\"execute\":\"device_add\",\"arguments\":{"
                    + "\"driver\":\"usb-host\","
                    + "\"id\":\"" + DEFAULT_DEVICE_ID + usbOtgDirectCount.incrementAndGet() + "\","
                    + "\"fd\":" + qemuFd + ","
                    + "\"bus\":\"" + DEFAULT_CONTROLLER_ID + "." + DEFAULT_BUS + "\"}}", true);

            Log.d(TAG, "plugIn: " + reponse);

            return QmpSender.isSuccess(QmpSender.getResult(reponse));
        } catch (Exception e) {
            Log.e(TAG, "plugIn failed: ", e);
        }

        return false;
    }

    public static class PickItemData {
        String deviceName;
        UsbDevice device;
        UsbDeviceConnection connection;
    }
}
