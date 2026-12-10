package hey.bread.vm.manager.database;

import com.anbui.elephant.database.DataCoordinationCenter;
import com.anbui.elephant.picker.PickerDialogListBuilder;
import com.anbui.elephant.utils.IOFileUtils;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import hey.bread.qemu.Config;
import hey.bread.vm.AppConfig;
import hey.bread.vm.manager.memory.RunManager;

import com.anbui.elephant.database.bread.DataItem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;

public class VmListManager {
    public static ArrayList<HashMap<String, Object>> getAllVmForPickRunningNoVncSocketOnly() {
        ArrayList<HashMap<String, Object>> listVm = getAllVmForPickRunningOnly();
        ArrayList<HashMap<String, Object>> list = new ArrayList<>();

        for (int i = 0; i < listVm.size(); i++) {
            if (!IOFileUtils.exists(Config.getLocalVNCSocketPath(Objects.requireNonNull(listVm.get(i).get("value")).toString()))) {
                list.add(listVm.get(i));
            }
        }

        return list;
    }

    public static ArrayList<HashMap<String, Object>> getAllVmForPickRunningVncSocketOnly() {
        ArrayList<HashMap<String, Object>> listVm = getAllVmForPickRunningOnly();
        ArrayList<HashMap<String, Object>> list = new ArrayList<>();

        for (int i = 0; i < listVm.size(); i++) {
            if (IOFileUtils.exists(Config.getLocalVNCSocketPath(Objects.requireNonNull(listVm.get(i).get("value")).toString()))) {
                list.add(listVm.get(i));
            }
        }

        return list;
    }

    public static ArrayList<HashMap<String, Object>> getAllVmForPickRunningOnly() {
        ArrayList<HashMap<String, Object>> listVm = getAllVmForPick();
        ArrayList<HashMap<String, Object>> list = new ArrayList<>();

        for (int i = 0; i < listVm.size(); i++) {
            Object value = listVm.get(i).get("value");
            if (value != null && RunManager.exist(value.toString())) {
                list.add(listVm.get(i));
            }
        }

        return list;
    }

    public static ArrayList<HashMap<String, Object>> getAllVmForPick() {
        List<DataItem> data = DataCoordinationCenter.get();

        PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();
        for (int i = 0; i < data.size(); i++) {
            if (data.get(i) != null && data.get(i).getName() != null && data.get(i).getId() != null)
                pickerDialogListBuilder.add(data.get(i).getName(), data.get(i).getId());
        }

        return pickerDialogListBuilder.getData();
    }

    public static boolean isValid() {
        return isValid(AppConfig.databaseFile);
    }

    public static boolean isValid(String filePath) {
        try {
            ArrayList<HashMap<String, Object>> vmList = new Gson().fromJson(IOFileUtils.read(filePath), new TypeToken<ArrayList<HashMap<String, Object>>>() {
            }.getType());

            return vmList != null;
        } catch (Exception e) {
            return false;
        }
    }
}
