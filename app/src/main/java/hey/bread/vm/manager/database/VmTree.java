package hey.bread.vm.manager.database;

import static hey.bread.vm.manager.database.DatabaseManager.NO_POSITION;

import android.content.Context;
import android.widget.ImageView;

import com.google.gson.Gson;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import hey.bread.vm.AppConfig;
import hey.bread.vm.R;
import hey.bread.vm.VMManager;
import hey.bread.vm.main.vms.DataMainRoms;
import hey.bread.vm.settings.SettingsData;
import hey.bread.vm.utils.FileUtils;

public class VmTree {
    public static final String TAG = "VmTree";
    public static final String MAIN_BRANCH = "main";
    public static final String TEMP_SUFFIX = "_temp_";

    public static boolean add(String branch, DataMainRoms vmConfig) {
        return DatabaseManager.add(getBranchPath(branch), vmConfig, true);
    }

    public static boolean edit(String branch, DataMainRoms vmConfig) {
        return DatabaseManager.set(getBranchPath(branch), vmConfig, true, true);
    }

    public static boolean move(String branch, DataMainRoms vmConfig, String newBranch) {
        if (!add(newBranch, vmConfig)) return false;
        return delete(branch, vmConfig.id);
    }

    public static boolean delete(String branch, String vmId) {
        return DatabaseManager.delete(getBranchPath(branch), vmId);
    }

    public static boolean delete(String branch, int position) {
        return DatabaseManager.delete(getBranchPath(branch), position);
    }

    public static boolean delete(String vmId) {
        File[] branchFiles = new File(AppConfig.vmTree).listFiles();
        if (branchFiles != null) {
            for (File f : branchFiles) {
                if (f.isFile() && f.getName().endsWith(".json")) {
                    if (delete(f.getName().replace(".json", ""), vmId)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    public static boolean createBranch(String branch, DataMainRoms branchConfig) {
        branchConfig.isFolder = true;
        long now = System.currentTimeMillis();
        branchConfig.created = now;
        branchConfig.edited = now;
        return add(branch, branchConfig);
    }

    public static boolean createBranch(String branch, String branchName) {
        DataMainRoms branchConfig = new DataMainRoms();
        branchConfig.name = branchName;
        branchConfig.id = VMManager.idGenerator() + VMManager.idGenerator();
        branchConfig.isFolder = true;
        long now = System.currentTimeMillis();
        branchConfig.created = now;
        branchConfig.edited = now;
        return add(branch, branchConfig);
    }

    public static boolean editBranch(String branch, DataMainRoms branchConfig) {
        if (!branchConfig.isFolder) branchConfig.isFolder = true;
        long now = System.currentTimeMillis();
        if (branchConfig.created <= 0) branchConfig.created = now;
        if (branchConfig.edited <= 0) branchConfig.edited = now;
        return edit(branch, branchConfig);
    }

    public static boolean pin(String branch, DataMainRoms config) {
        config.pin = !config.pin;
        return edit(branch, config);
    }

    public static boolean rename(String branch, DataMainRoms config, String newName) {
        config.name = newName;
        config.edited = System.currentTimeMillis();
        return edit(branch, config);
    }

    public static boolean deleteBranch(String branch, String folderId) {
        List<DataMainRoms> list = getList(folderId);
        if (list != null && !list.isEmpty()) {
            for (int i = 0; i < list.size(); i++) {
                add(MAIN_BRANCH, list.get(i));
            }
        }

        FileUtils.delete(getBranchPath(folderId));
        FileUtils.delete(getThumbnailPath(folderId));
        return delete(branch, folderId);
    }

    public static String getBranchPath() {
        return getBranchPath(null);
    }

    public static String getBranchPath(String branchName) {
        return AppConfig.vmTree + (branchName != null && !branchName.isEmpty() ? branchName : MAIN_BRANCH) + ".json";
    }

    public static ArrayList<DataMainRoms> getList() {
        return DatabaseManager.read(getBranchPath(MAIN_BRANCH), true);
    }

    public static ArrayList<DataMainRoms> getList(String branch) {
        return DatabaseManager.read(getBranchPath(branch), true);
    }

    public static ArrayList<DataMainRoms> getSortedList(Context context, String branch) {
        return sort(context, getList(branch));
    }

    public static ArrayList<DataMainRoms> getSortedList(Context context, ArrayList<DataMainRoms> list) {
        return sort(context, list);
    }

    public static ArrayList<DataMainRoms> sort(Context context, ArrayList<DataMainRoms> list) {
        if (list == null) return null;
        if (list.isEmpty()) return list;

        ArrayList<DataMainRoms> sortedList = new ArrayList<>(list);

        if (SettingsData.sort(context) == AppConfig.SORT_BY_NAME) {
            Collections.sort(sortedList, (o1, o2) -> {
                if (o1.name == null && o2.name == null) return 0;
                if (o1.name == null) return 1;
                if (o2.name == null) return -1;

                return o1.name.compareToIgnoreCase(o2.name);
            });
        } else if (SettingsData.sort(context) == AppConfig.SORT_BY_LATEST) {
            Collections.sort(sortedList, (o1, o2) -> Long.compare(o2.created, o1.created));
        }

        Collections.sort(sortedList, (o1, o2) -> {
            if (o1 == null && o2 == null) return 0;
            if (o1 == null) return 1;
            if (o2 == null) return -1;
            if (o1.pin && !o2.pin) return -1;
            if (!o1.pin && o2.pin) return 1;
            if (o1.isFolder && !o2.isFolder) return -1;
            if (!o1.isFolder && o2.isFolder) return 1;

            return 0;
        });

        return sortedList;
    }

    public static List<DataMainRoms> sort(Context context, List<DataMainRoms> list) {
        if (list == null) return null;
        if (list.isEmpty()) return list;

        List<DataMainRoms> sortedList = new ArrayList<>(list);

        if (SettingsData.sort(context) == AppConfig.SORT_BY_NAME) {
            Collections.sort(sortedList, (o1, o2) -> {
                if (o1.name == null && o2.name == null) return 0;
                if (o1.name == null) return 1;
                if (o2.name == null) return -1;

                return o1.name.compareToIgnoreCase(o2.name);
            });
        } else if (SettingsData.sort(context) == AppConfig.SORT_BY_LATEST) {
            Collections.sort(sortedList, (o1, o2) -> Long.compare(o2.created, o1.created));
        }

        Collections.sort(sortedList, (o1, o2) -> {
            if (o1 == null && o2 == null) return 0;
            if (o1 == null) return 1;
            if (o2 == null) return -1;
            if (o1.pin && !o2.pin) return -1;
            if (!o1.pin && o2.pin) return 1;
            if (o1.isFolder && !o2.isFolder) return -1;
            if (!o1.isFolder && o2.isFolder) return 1;

            return 0;
        });

        return sortedList;
    }

    public static int getPinedItemCount(String branch) {
        int count = 0;
        List<DataMainRoms> list = getList(branch);
        if (list == null || list.isEmpty()) return 0;
        for (DataMainRoms item : list) {
            if (item.pin) count++;
        }
        return count;
    }

    public static boolean canMoveUp(Context context, String branch, String vmId) {
        if (SettingsData.sort(context) != AppConfig.SORT_BY_DEFAULT) return false;

        ArrayList<DataMainRoms> list = getSortedList(context, branch);
        if (list == null || list.isEmpty()) return false;
        int position = DatabaseManager.getPosition(list, vmId);
        if (position == NO_POSITION) return false;
        return position > 0 && (list.get(position).pin == list.get(position - 1).pin) && (list.get(position).isFolder == list.get(position - 1).isFolder);
    }

    public static boolean canMoveDown(Context context, String branch, String vmId) {
        if (SettingsData.sort(context) != AppConfig.SORT_BY_DEFAULT) return false;

        ArrayList<DataMainRoms> list = getSortedList(context, branch);
        if (list == null || list.isEmpty()) return false;
        int position = DatabaseManager.getPosition(list, vmId);
        if (position == NO_POSITION) return false;
        return position < list.size() - 1 && (list.get(position).pin == list.get(position + 1).pin) && (list.get(position).isFolder == list.get(position + 1).isFolder);
    }

    public static boolean moveUp(Context context, String branch, String vmId) {
        if (!canMoveUp(context, branch, vmId)) return false;

        ArrayList<DataMainRoms> list = getList(branch);
        if (list == null || list.isEmpty()) return false;

        int position = DatabaseManager.getPosition(list, vmId);
        if (position == NO_POSITION) return false;

        ArrayList<DataMainRoms> sortedList = getSortedList(context, list);
        if (sortedList == null || sortedList.isEmpty()) return false;

        int positionSorted = DatabaseManager.getPosition(sortedList, vmId);
        if (positionSorted == NO_POSITION) return false;

        if (positionSorted - 1 < 0) return false;
        String previousItemId = sortedList.get(positionSorted - 1).id;
        if (!VmListManager.isValidId(previousItemId)) return false;

        int newPosition = DatabaseManager.getPosition(list, previousItemId);
        if (newPosition == NO_POSITION) return false;

        DataMainRoms item = list.get(position);
        list.remove(position);

        if (position < newPosition) {
            newPosition--;
        }

        list.add(newPosition, item);

        return FileUtils.writeString(AppConfig.vmTree, branch + ".json", new Gson().toJson(list));
    }

    public static boolean moveDown(Context context, String branch, String vmId) {
        if (!canMoveDown(context, branch, vmId)) return false;

        ArrayList<DataMainRoms> list = getList(branch);
        if (list == null || list.isEmpty()) return false;

        int position = DatabaseManager.getPosition(list, vmId);
        if (position == NO_POSITION) return false;

        ArrayList<DataMainRoms> sortedList = getSortedList(context, list);
        if (sortedList == null || sortedList.isEmpty()) return false;

        int positionSorted = DatabaseManager.getPosition(sortedList, vmId);
        if (positionSorted == NO_POSITION) return false;

        if (positionSorted + 1 >= sortedList.size()) return false;
        String nextItemId = sortedList.get(positionSorted + 1).id;
        if (!VmListManager.isValidId(nextItemId)) return false;

        int newPosition = DatabaseManager.getPosition(list, nextItemId);
        if (newPosition == NO_POSITION) return false;

        DataMainRoms item = list.get(position);
        list.remove(position);

        if (position > newPosition) {
            newPosition++;
        }

        list.add(newPosition, item);

        return FileUtils.writeString(AppConfig.vmTree, branch + ".json", new Gson().toJson(list));
    }

    public static boolean saveThumbnail(String branch) {
        return FileUtils.move(getTempThumbnailPath(branch), getThumbnailPath(branch));
    }

    public static String getThumbnailPath(String branch) {
        FileUtils.createDirectory(AppConfig.vmTreeThumbnail);
        return AppConfig.vmTreeThumbnail + branch + ".png";
    }

    public static String getTempThumbnailPath(String branch) {
        FileUtils.createDirectory(AppConfig.vmTreeThumbnail);
        return AppConfig.vmTreeThumbnail + TEMP_SUFFIX + branch + ".png";
    }

    public static void quickCleanUp() {
        File thumbnailDir = new File(AppConfig.vmTreeThumbnail);
        if (thumbnailDir.listFiles() == null) return;
        for (File file : Objects.requireNonNull(thumbnailDir.listFiles())) {
            if (file.getName().startsWith(TEMP_SUFFIX)) {
                file.delete();
            }
        }
    }

    public static boolean createBackup(String branch) {
        FileUtils.createDirectory(AppConfig.vmTreeBackup);
        return FileUtils.copyFile(getBranchPath(branch), AppConfig.vmTreeBackup);
    }

    public static int getDefaultThumbnail(String name) {
        String itemName = name.toLowerCase();
        if (itemName.contains("linux") || itemName.contains("ubuntu") || itemName.contains("debian") || itemName.contains("arch") || itemName.contains("kali")) {
            return R.drawable.thumbnail_linux;
        } else if (itemName.contains("windows")) {
            return R.drawable.thumbnail_windows;
        } else if (itemName.contains("macos") || itemName.contains("mac os")) {
            return R.drawable.thumbnail_macos;
        } else if (itemName.contains("android")) {
            return R.drawable.thumbnail_android;
        } else {
            return R.drawable.default_vm_thumbnail;
        }
    }
}
