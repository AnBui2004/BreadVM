package hey.bread.vm.manager.memory;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class RunManager {
    static ConcurrentMap<String, String> vmCommand = new ConcurrentHashMap<>();
    static ConcurrentMap<String, Set<UsbOtgMemoryData>> vmOtg = new ConcurrentHashMap<>();

    public static boolean exist(String vmId) {
        return vmCommand.get(vmId) != null;
    }

    public static void addCommand(String vmId, String command) {
        vmCommand.put(vmId, command);
    }

    public static String getCommand(String vmId) {
        return vmCommand.get(vmId) == null ? "" : vmCommand.get(vmId);
    }

    public static void addOtg(String vmId, String name, String id) {
        Set<UsbOtgMemoryData> usbOtgMemoryDataSet = vmOtg.get(vmId);
        if (usbOtgMemoryDataSet == null)
            usbOtgMemoryDataSet = new HashSet<>();
        UsbOtgMemoryData usbOtgMemoryData = new UsbOtgMemoryData();
        usbOtgMemoryData.name = name;
        usbOtgMemoryData.id = id;
        usbOtgMemoryDataSet.add(usbOtgMemoryData);
        vmOtg.put(vmId, usbOtgMemoryDataSet);
    }

    public static Set<UsbOtgMemoryData> getOtg(String vmId) {
        return vmOtg.get(vmId);
    }

    public static void removeOtgDevice(String vmId, String deviceId) {
        Set<UsbOtgMemoryData> usbOtgMemoryDataSet = vmOtg.get(vmId);
        if (usbOtgMemoryDataSet == null) return;
        Set<UsbOtgMemoryData> newUsbOtgMemoryDataSet = new HashSet<>();
        for (UsbOtgMemoryData data : usbOtgMemoryDataSet) {
            if (!data.id.equals(deviceId)) {
                newUsbOtgMemoryDataSet.add(data);
            }
        }
        vmOtg.put(vmId, newUsbOtgMemoryDataSet);
    }

    public static void removeOtg(String vmId) {
        vmOtg.remove(vmId);
    }

    public static void remove(String vmId) {
        vmCommand.remove(vmId);
        vmOtg.remove(vmId);
    }

    public static void clear() {
        vmCommand.clear();
        vmOtg.clear();
    }
}
