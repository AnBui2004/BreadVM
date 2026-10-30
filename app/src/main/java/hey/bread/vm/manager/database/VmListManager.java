package hey.bread.vm.manager.database;

import android.content.Context;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.google.gson.reflect.TypeToken;
import hey.bread.qemu.Config;
import hey.bread.vm.AppConfig;
import hey.bread.vm.main.vms.DataMainRoms;
import hey.bread.vm.utils.FileUtils;
import hey.bread.vm.utils.UniversalPickerDialog;

import java.io.File;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;

public class VmListManager {
    public static ArrayList<HashMap<String, Object>> getAllVmForPickRunningNoVncSocketOnly() {
        ArrayList<HashMap<String, Object>> listVm = getAllVmForPickRunningOnly();
        ArrayList<HashMap<String, Object>> list = new ArrayList<>();

        for (int i = 0; i < listVm.size(); i++) {
            if (!FileUtils.isFileExists(Config.getLocalVNCSocketPath(Objects.requireNonNull(listVm.get(i).get("value")).toString()))) {
                list.add(listVm.get(i));
            }
        }

        return list;
    }

    public static ArrayList<HashMap<String, Object>> getAllVmForPickRunningVncSocketOnly() {
        ArrayList<HashMap<String, Object>> listVm = getAllVmForPickRunningOnly();
        ArrayList<HashMap<String, Object>> list = new ArrayList<>();

        for (int i = 0; i < listVm.size(); i++) {
            if (FileUtils.isFileExists(Config.getLocalVNCSocketPath(Objects.requireNonNull(listVm.get(i).get("value")).toString()))) {
                list.add(listVm.get(i));
            }
        }

        return list;
    }

    public static ArrayList<HashMap<String, Object>> getAllVmForPickRunningOnly() {
        ArrayList<HashMap<String, Object>> listVm = getAllVmForPick();
        ArrayList<HashMap<String, Object>> list = new ArrayList<>();

        for (int i = 0; i < listVm.size(); i++) {
            if (FileUtils.isFileExists(Config.getLocalQMPSocketPath(Objects.requireNonNull(listVm.get(i).get("value")).toString()))) {
                list.add(listVm.get(i));
            }
        }

        return list;
    }

    public static ArrayList<HashMap<String, Object>> getAllVmForPick() {
        ArrayList<HashMap<String, Object>> list = new ArrayList<>();

        List<DataMainRoms> data = DatabaseCenter.get();

        for (int i = 0; i < data.size(); i++) {
            if (data.get(i) != null && data.get(i).name != null && data.get(i).id != null)
                UniversalPickerDialog.putToList(list, data.get(i).name, data.get(i).id);
        }

        return list;
    }

    public static boolean isValidId(String vmId) {
        if (vmId == null || vmId.isEmpty())
            return false;

        return vmId.matches("^[a-zA-Z0-9_]+$");
    }

    public static boolean isValid() {
        return isValid(AppConfig.romsdatajson);
    }

    public static boolean isValid(String filePath) {
        try {
            ArrayList<HashMap<String, Object>> vmList = new Gson().fromJson(FileUtils.readAFile(filePath), new TypeToken<ArrayList<HashMap<String, Object>>>() {
            }.getType());

            return vmList != null;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean isSameVmConfigWithOnUi(DataMainRoms config1, DataMainRoms config2) {
        if (config1.isEnabled != config2.isEnabled) return false;
        if (config1.pin != config2.pin) return false;
        if (config1.isFolder != config2.isFolder) return false;
        return isSameVmConfig(config1, config2);
    }

    public static boolean isSameVmConfig(DataMainRoms config1, DataMainRoms config2) {
        if (config1.edited != config2.edited) return false;
        if (config1.created != config2.created) return false;

        if (!config1.id.equals(config2.id)) return false;
        if (!config1.arch.equals(config2.arch)) return false;
        if (!config1.thumbnail.equals(config2.thumbnail)) return false;
        if (!config1.name.equals(config2.name)) return false;

        if (config1.machine != config2.machine) return false;
        if (config1.hpet != config2.hpet) return false;

        if (config1.cpu != config2.cpu) return false;
        if (config1.cores != config2.cores) return false;
        if (config1.threads != config2.threads) return false;
        if (config1.nvirt != config2.nvirt) return false;

        if (config1.memory != config2.memory) return false;

        if (config1.battery != config2.battery) return false;
        if (config1.wifi != config2.wifi) return false;

        if (!config1.hd0.equals(config2.hd0)) return false;
        if (!config1.hd1.equals(config2.hd1)) return false;
        if (config1.hdInterface != config2.hdInterface) return false;
        if (config1.hdL2CacheSize != config2.hdL2CacheSize) return false;

        if (!config1.cdrom0.equals(config2.cdrom0)) return false;
        if (!config1.cdrom1.equals(config2.cdrom1)) return false;

        if (!config1.fda.equals(config2.fda)) return false;
        if (!config1.fdb.equals(config2.fdb)) return false;

        if (config1.sharedFolder != config2.sharedFolder) return false;

        if (config1.usbController != config2.usbController) return false;
        if (config1.mouse != config2.mouse) return false;
        if (config1.keyboard != config2.keyboard) return false;

        if (config1.graphicCard != config2.graphicCard) return false;

        if (config1.networkCard != config2.networkCard) return false;

        if (config1.soundCard != config2.soundCard) return false;

        if (config1.bootFrom != config2.bootFrom) return false;
        if (config1.isShowBootMenu != config2.isShowBootMenu) return false;
        if (config1.isUseLocalTime != config2.isUseLocalTime) return false;
        if (config1.isUseUefi != config2.isUseUefi) return false;
        if (config1.isUseDefaultBios != config2.isUseDefaultBios) return false;

        if (config1.accel != config2.accel) return false;
        if (config1.accelCacheSize != config2.accelCacheSize) return false;

        if (!config1.extra.equals(config2.extra)) return false;

        return true;
    }
}
