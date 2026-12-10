package hey.bread.vm.manager.device;

import android.app.Activity;
import android.content.Context;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbDeviceConnection;
import android.hardware.usb.UsbManager;
import android.util.Log;
import android.widget.Toast;

import com.anbui.elephant.picker.PickerDialog;
import com.anbui.elephant.picker.PickerDialogListBuilder;
import com.anbui.elephant.utils.usb.UsbHelper;
import com.anbui.elephant.utils.usb.UsbKeeper;

import org.json.JSONObject;

import java.io.FileDescriptor;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Set;
import java.util.UUID;

import hey.bread.qemu.Config;
import hey.bread.qemu.utils.QmpClient;
import hey.bread.vm.R;
import hey.bread.vm.manager.VmFileManager;
import hey.bread.vm.manager.param.ParamManager;
import hey.bread.vm.manager.qmp.QmpSender;
import hey.bread.vm.manager.memory.RunManager;
import hey.bread.vm.manager.memory.UsbOtgMemoryData;
import hey.bread.vm.utils.DialogUtils;

public class UsbOtgDirectManager {
    static final String TAG = "UsbOtgDirectManager";

    public static final String DEFAULT_DEVICE_ID = "usb-otg-device-";
    public static final String DEFAULT_CONTROLLER_ID = "usb-otg-hub";
    public static final String DEFAULT_BUS = "0";

    public interface UsbOtgDirectManagerPickCallBack {
        void onPicked(PickItemData pickItemData);
    }

    public static void pick(Activity activity, String vmId, boolean isPlugIn) {
        if (!ParamManager.hasUsb(RunManager.getCommand(vmId))) {
            DialogUtils.oopsDialog(activity, activity.getString(R.string.this_vm_does_not_have_a_usb_controller_available_please_edit_the_vm_and_add_one));
            RunManager.removeOtg(vmId);
            return;
        }

        UsbManager usbManager = (UsbManager) activity.getSystemService(Context.USB_SERVICE);
        HashMap<String, UsbDevice> deviceList = usbManager.getDeviceList();

        if (deviceList == null || deviceList.isEmpty()) {
            DialogUtils.oopsDialog(activity, activity.getString(R.string.no_devices_are_available));
            RunManager.removeOtg(vmId);
            return;
        }

        Set<UsbOtgMemoryData> usbOtgMemoryData = RunManager.getOtg(vmId);
        if (!isPlugIn && (usbOtgMemoryData == null || usbOtgMemoryData.isEmpty())) {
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

                    String deviceKey = device.getSerialNumber() != null ? UUID.nameUUIDFromBytes(device.getSerialNumber().getBytes(StandardCharsets.UTF_8)).toString() : UUID.nameUUIDFromBytes(((deviceName == null ? "" : deviceName) + device.getDeviceId()).getBytes(StandardCharsets.UTF_8)).toString();

                    if (!isPlugIn) {
                        boolean isPluggedIn = false;
                        for (UsbOtgMemoryData data : usbOtgMemoryData) {
                            isPluggedIn = data.id.equals(deviceKey);
                        }
                        if (!isPluggedIn) return;
                    }

                    PickItemData pickData = new PickItemData();
                    pickData.deviceName = deviceName;
                    pickData.deviceKey = deviceKey;
                    pickData.device = device;
                    pickData.connection = connection;

                    grantedList.add(pickData);
                    completedCount[0]++;

                    if (completedCount[0] == deviceList.size()) {
                        showPickDialog(activity, grantedList, pickItemData -> {
                            if (isPlugIn)
                                startPlugIn(activity, vmId, pickItemData);
                            else
                                startUnPlug(activity, vmId, pickItemData);
                        });
                    }
                }

                @Override
                public void onDenied(UsbDevice device) {
                    completedCount[0]++;

                    if (completedCount[0] == deviceList.size()) {
                        showPickDialog(activity, grantedList, pickItemData -> {
                            if (isPlugIn)
                                startPlugIn(activity, vmId, pickItemData);
                            else
                                startUnPlug(activity, vmId, pickItemData);
                        });
                    }
                }
            });
        }
    }

    public static void showPickDialog(Activity activity, ArrayList<PickItemData> connectionList, UsbOtgDirectManagerPickCallBack callBack) {
        if (connectionList.isEmpty()) {
            DialogUtils.oopsDialog(activity, activity.getString(R.string.no_devices_are_available));
            return;
        }

        if (connectionList.size() == 1) {
            callBack.onPicked(connectionList.get(0));
            return;
        }

        PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();

        for (int i = 0; i < connectionList.size(); i++) {
            pickerDialogListBuilder.add(connectionList.get(i).deviceName, "");
        }

        PickerDialog.show(activity, pickerDialogListBuilder.getData(), -1, (position, name, value) -> {
            callBack.onPicked(connectionList.get(position));
        }, activity.getString(R.string.devices));
    }

    public static void startPlugIn(Activity activity, String vmId, PickItemData pickItemData) {
        UsbKeeper.hold(vmId, pickItemData.connection);

        if (UsbOtgDirectManager.plugIn(pickItemData.connection, vmId, pickItemData.deviceName, pickItemData.deviceKey)) {
            Toast.makeText(activity, activity.getString(R.string.has_been_plugged_in, pickItemData.deviceName), Toast.LENGTH_SHORT).show();
        } else {
            DialogUtils.oopsDialog(activity, activity.getString(R.string.usb_otg_plug_failed_tips));
        }
    }

    public static boolean plugIn(UsbDeviceConnection connection, String vmId, String name, String id) {
        int usbFd = connection.getFileDescriptor();
        if (usbFd < 0) {
            return false;
        }

        try {
            FileDescriptor fileDescriptor = new FileDescriptor();
            Field field = FileDescriptor.class.getDeclaredField("descriptor");
            field.setAccessible(true);
            field.setInt(fileDescriptor, usbFd);

            String reponse = QmpClient.sendCommand(vmId, "{\"execute\":\"add-fd\",\"arguments\":{}}", fileDescriptor);
            Log.d(TAG, "plugIn: " + reponse);


            int qemuFd = new JSONObject(reponse)
                    .getJSONObject("return")
                    .getInt("fd");

            String deviceId = DEFAULT_DEVICE_ID + id;

            reponse = QmpSender.sendRawJson(vmId, "{\"execute\":\"device_add\",\"arguments\":{"
                    + "\"driver\":\"usb-host\","
                    + "\"id\":\"" + deviceId + "\","
                    + "\"fd\":" + qemuFd + ","
                    + "\"bus\":\"" + DEFAULT_CONTROLLER_ID + "." + DEFAULT_BUS + "\"}}", true);

            RunManager.addOtg(vmId, name, id);

            Log.d(TAG, "plugIn: " + reponse);

            return QmpSender.isSuccess(QmpSender.getResult(reponse));
        } catch (Exception e) {
            Log.e(TAG, "plugIn failed: ", e);
        }

        return false;
    }

    public static void startUnPlug(Activity activity, String vmId, PickItemData pickItemData) {
        String devices = QmpSender.send(vmId, "info usb");
        if (!devices.contains(pickItemData.deviceKey) || unPlug(vmId, pickItemData.deviceKey)) {
            RunManager.removeOtgDevice(vmId, pickItemData.deviceKey);
            Toast.makeText(activity, activity.getString(R.string.has_been_disconnected, pickItemData.deviceName), Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(activity, activity.getString(R.string.something_went_wrong_please_try_again_later), Toast.LENGTH_SHORT).show();
        }
    }

    public static boolean unPlug(String vmId, String id) {
        return QmpSender.isSuccess(QmpSender.send(vmId, "device_del " + DEFAULT_DEVICE_ID + id));
    }

    public static class PickItemData {
        String deviceName;
        String deviceKey;
        UsbDevice device;
        UsbDeviceConnection connection;
    }
}
