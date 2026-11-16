package hey.bread.vm.manager.database;

import com.anbui.elephant.utils.IOFileUtils;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.util.ArrayList;
import java.util.Objects;

import hey.bread.vm.main.vms.DataMainRoms;

public class DatabaseManager {
    public static final int NO_POSITION = -1;

    public static boolean initializeFile(String path) {
        return IOFileUtils.writeString(path, "[]");
    }

    public static String checkAndInitializeFile(String path) {
        String raw;
        if (!IOFileUtils.exists(path)) {
            return initializeFile(path) ? "[]" : null;
        } else {
            raw = IOFileUtils.read(path);
            if (raw == null || raw.isEmpty()) {
                return initializeFile(path) ? "[]" : null;
            } else {
                return raw;
            }
        }
    }

    public static boolean add(String path, DataMainRoms item) {
        return add(path, item, false);
    }

    public static boolean add(String path, DataMainRoms item, boolean isInitializeIfNeeded) {
        if (item == null) return false;

        ArrayList<DataMainRoms> list = isInitializeIfNeeded ? read(path, true) : read(path);
        if (list == null) return false;

        list.add(0, item);
        return write(path, list);
    }

    public static boolean add(String path, String raw) {
        return add(path, raw, false);
    }

    public static boolean add(String path, String raw, boolean isInitializeIfNeeded) {
        return add(path, new Gson().fromJson(raw, DataMainRoms.class), isInitializeIfNeeded);
    }

    public static boolean set(String path, DataMainRoms item) {
        return set(path, item, false, false);
    }

    public static boolean set(String path, DataMainRoms item, boolean isAutoAdd) {
        return set(path, item, isAutoAdd, false);
    }

    public static boolean set(String path, DataMainRoms item, boolean isAutoAdd, boolean isInitializeIfNeeded) {
        ArrayList<DataMainRoms> list = isInitializeIfNeeded ? read(path, true) : read(path);

        if (list == null) return false;

        int position = getPosition(list, item.id);
        if (position == NO_POSITION) {
            if (isAutoAdd) {
                list.add(0, item);
                return write(path, list);
            }
        }

        list.set(position, item);
        return write(path, list);
    }

    public static void set(ArrayList<DataMainRoms> list, DataMainRoms item) {
        int position = getPosition(list, item.id);
        if (position == NO_POSITION) return;

        list.set(position, item);
    }

    public static boolean delete(String path, String id) {
        ArrayList<DataMainRoms> list = read(path);

        if (list == null || list.isEmpty()) return false;

        int position = getPosition(list, id);
        if (position == NO_POSITION) return false;

        list.remove(position);
        return write(path, list);
    }

    public static boolean delete(String path, int position) {
        ArrayList<DataMainRoms> list = read(path);

        if (list == null || list.isEmpty() || position < 0 || position > list.size() - 1) return false;

        list.remove(position);
        return write(path, list);
    }

    public static void delete(ArrayList<DataMainRoms> list, String id) {
        int position = getPosition(list, id);
        if (position == NO_POSITION) return;

        list.remove(position);
    }

    public static boolean isExist(String path, String id) {
        return getPosition(read(path), id) != NO_POSITION;
    }

    public static boolean isExist(ArrayList<DataMainRoms> list, String id) {
        return getPosition(list, id) != NO_POSITION;
    }

    public static int getPosition(String path, String id) {
        return getPosition(read(path), id);
    }

    public static int getPosition(ArrayList<DataMainRoms> list, String id) {

        if (list == null || list.isEmpty()) return NO_POSITION;

        for (int i = 0; i < list.size(); i++) {
            DataMainRoms item = list.get(i);
            if (item != null && item.id != null && Objects.requireNonNull(item.id).equals(id))
                return i;
        }

        return NO_POSITION;
    }

    public static ArrayList<DataMainRoms> read(String path, boolean isInitializeIfNeeded) {
        String raw;

        if (isInitializeIfNeeded) {
            if (!IOFileUtils.exists(path)) {
                return initializeFile(path) ? new ArrayList<>() : null;
            } else {
                raw = IOFileUtils.read(path);
                if (raw == null || raw.isEmpty()) {
                    return initializeFile(path) ? new ArrayList<>() : null;
                } else {
                    return readRaw(raw);
                }
            }
        }

        return read(path);
    }

    public static ArrayList<DataMainRoms> read(String path) {
        return readRaw(IOFileUtils.read(path));
    }

    public static ArrayList<DataMainRoms> readRaw(String raw) {
        if (raw == null) return null;

        try {
            return new Gson().fromJson(raw, new TypeToken<ArrayList<DataMainRoms>>() {
            }.getType());
        } catch (Exception e) {
            return null;
        }
    }

    public static DataMainRoms readItem(String path) {
        return readItemRaw(IOFileUtils.read(path));
    }

    public static DataMainRoms readItemRaw(String raw) {
        if (raw == null) return null;

        try {
            return new Gson().fromJson(raw, new TypeToken<DataMainRoms>() {
            }.getType());
        } catch (Exception e) {
            return null;
        }
    }

    public static boolean write(String path, ArrayList<DataMainRoms> list) {
        return IOFileUtils.writeString(path, new Gson().toJson(list));
    }
}
