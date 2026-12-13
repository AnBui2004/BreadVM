package com.anbui.elephant.database;

import static androidx.recyclerview.widget.RecyclerView.NO_POSITION;

import android.app.Activity;
import android.content.Context;

import com.anbui.elephant.ElephantConfigs;
import com.anbui.elephant.R;
import com.anbui.elephant.database.bread.DataItem;
import com.anbui.elephant.picker.PickerDialog;
import com.anbui.elephant.picker.PickerDialogListBuilder;
import com.anbui.elephant.utils.IOFileUtils;
import com.google.gson.Gson;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class DatabaseTree {
    public static final String TAG = "VmTree";
    public static final String MAIN_BRANCH = "main";
    public static final String TEMP_SUFFIX = "_temp_";

    public static boolean add(String branch, DataItem vmConfig) {
        return DatabaseManager.add(getBranchPath(branch), vmConfig, true);
    }

    public static boolean edit(String branch, DataItem vmConfig) {
        return DatabaseManager.set(getBranchPath(branch), vmConfig, true, true);
    }

    public static boolean move(String branch, DataItem vmConfig, String newBranch) {
        if (!add(newBranch, vmConfig)) return false;
        if (delete(branch, vmConfig.getId())) {
            return true;
        } else {
            delete(newBranch, vmConfig.getId());
            return false;
        }
    }

    public static boolean delete(String branch, String vmId) {
        return DatabaseManager.delete(getBranchPath(branch), vmId);
    }

    public static boolean delete(String branch, int position) {
        return DatabaseManager.delete(getBranchPath(branch), position);
    }

    public static boolean delete(String vmId) {
        File[] branchFiles = new File(ElephantConfigs.DATABASE_TREE_FOLDER).listFiles();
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

    public static boolean createBranch(String branch, DataItem branchConfig) {
        if (!IdManager.isValid(branchConfig.getId()))
            branchConfig.setId(getNewBranchId(branchConfig.getId()));
        branchConfig.setFolder(true);
        long now = System.currentTimeMillis();
        branchConfig.setCreated(now);
        branchConfig.setEdited(now);
        return add(branch, branchConfig);
    }

    public static boolean createBranch(String branch, String branchName) {
        DataItem branchConfig = new DataItem();
        branchConfig.setName(branchName);
        branchConfig.setId(getNewBranchId());
        branchConfig.setFolder(true);
        long now = System.currentTimeMillis();
        branchConfig.setCreated(now);
        branchConfig.setEdited(now);
        return add(branch, branchConfig);
    }

    public static String getNewBranchId() {
        return getNewBranchId(null);
    }

    public static String getNewBranchId(String id) {
        if (id != null && IOFileUtils.exists(DatabaseTree.getBranchPath(id)))
            return id;

        String newId;

        do newId = IdManager.generate();
        while (IOFileUtils.exists(DatabaseTree.getBranchPath(newId)));

        return newId;
    }

    public static boolean editBranch(String branch, DataItem branchConfig) {
        if (!branchConfig.isFolder()) branchConfig.setFolder(true);
        long now = System.currentTimeMillis();
        if (branchConfig.getCreated() <= 0) branchConfig.setCreated(now);
        if (branchConfig.getEdited() <= 0) branchConfig.setEdited(now);
        return edit(branch, branchConfig);
    }

    public static boolean pin(String branch, DataItem config) {
        config.setPin(!config.isPin());
        return edit(branch, config);
    }

    public static boolean rename(String branch, DataItem config, String newName) {
        config.setName(newName);
        config.setEdited(System.currentTimeMillis());
        return edit(branch, config);
    }

    public static boolean deleteBranch(String branch, String folderId) {
        return deleteBranch(branch, folderId, MAIN_BRANCH);
    }

    public static boolean deleteBranch(String branch, String folderId, String parentBranch) {
        List<DataItem> list = getList(folderId);
        if (list != null && !list.isEmpty()) {
            for (int i = 0; i < list.size(); i++) {
                add(parentBranch, list.get(i));
            }
        }

        IOFileUtils.delete(getBranchPath(folderId));
        IOFileUtils.delete(getThumbnailPath(folderId));
        return delete(branch, folderId);
    }

    public static String getBranchPath() {
        return getBranchPath(null);
    }

    public static String getBranchPath(String branchName) {
        return ElephantConfigs.DATABASE_TREE_FOLDER + (branchName != null && !branchName.isEmpty() ? branchName : MAIN_BRANCH) + ".json";
    }

    public static ArrayList<DataItem> getList() {
        return DatabaseManager.read(getBranchPath(MAIN_BRANCH), true);
    }

    public static ArrayList<DataItem> getList(String branch) {
        return DatabaseManager.read(getBranchPath(branch), true);
    }

    public static ArrayList<DataItem> getSortedList(Context context, String branch) {
        return sort(context, getList(branch));
    }

    public static ArrayList<DataItem> getSortedList(Context context, ArrayList<DataItem> list) {
        return sort(context, list);
    }

    public static ArrayList<DataItem> sort(Context context, ArrayList<DataItem> list) {
        if (list == null) return null;
        if (list.isEmpty()) return list;

        ArrayList<DataItem> sortedList = new ArrayList<>(list);

        DatabaseSettingsData databaseSettingsData = new DatabaseSettingsData(context);

        if (databaseSettingsData.sortBy() == DatabaseConfigs.SORT_BY_NAME) {
            Collections.sort(sortedList, (o1, o2) -> {
                if (o1.getName() == null && o2.getName() == null) return 0;
                if (o1.getName() == null) return 1;
                if (o2.getName() == null) return -1;

                return o1.getName().compareToIgnoreCase(o2.getName());
            });
        } else if (databaseSettingsData.sortBy() == DatabaseConfigs.SORT_BY_LATEST) {
            Collections.sort(sortedList, (o1, o2) -> Long.compare(o2.getCreated(), o1.getCreated()));
        }

        Collections.sort(sortedList, (o1, o2) -> {
            if (o1 == null && o2 == null) return 0;
            if (o1 == null) return 1;
            if (o2 == null) return -1;
            if (o1.isPin() && !o2.isPin()) return -1;
            if (!o1.isPin() && o2.isPin()) return 1;
            if (o1.isFolder() && !o2.isFolder()) return -1;
            if (!o1.isFolder() && o2.isFolder()) return 1;

            return 0;
        });

        return sortedList;
    }

    public static List<DataItem> sort(Context context, List<DataItem> list) {
        if (list == null) return null;
        if (list.isEmpty()) return list;

        List<DataItem> sortedList = new ArrayList<>(list);

        DatabaseSettingsData databaseSettingsData = new DatabaseSettingsData(context);

        if (databaseSettingsData.sortBy() == DatabaseConfigs.SORT_BY_NAME) {
            Collections.sort(sortedList, (o1, o2) -> {
                if (o1.getName() == null && o2.getName() == null) return 0;
                if (o1.getName() == null) return 1;
                if (o2.getName() == null) return -1;

                return o1.getName().compareToIgnoreCase(o2.getName());
            });
        } else if (databaseSettingsData.sortBy() == DatabaseConfigs.SORT_BY_LATEST) {
            Collections.sort(sortedList, (o1, o2) -> Long.compare(o2.getCreated(), o1.getCreated()));
        }

        Collections.sort(sortedList, (o1, o2) -> {
            if (o1 == null && o2 == null) return 0;
            if (o1 == null) return 1;
            if (o2 == null) return -1;
            if (o1.isPin() && !o2.isPin()) return -1;
            if (!o1.isPin() && o2.isPin()) return 1;
            if (o1.isFolder() && !o2.isFolder()) return -1;
            if (!o1.isFolder() && o2.isFolder()) return 1;

            return 0;
        });

        return sortedList;
    }

    public static void changeSortSetting(Activity activity, Runnable onChanged) {
        int current = new DatabaseSettingsData(activity).sortBy();

        PickerDialogListBuilder pickerDialogListBuilder = new PickerDialogListBuilder();
        pickerDialogListBuilder.add(activity.getString(R.string.defaulttext));
        pickerDialogListBuilder.add(activity.getString(R.string.name));
        pickerDialogListBuilder.add(activity.getString(R.string.latest));

        PickerDialog.show(activity, pickerDialogListBuilder.getData(), current, ((position, name, value) -> {
            if (current == position) return;
            new DatabaseSettingsData(activity).sortBy(position);
           if (onChanged != null) onChanged.run();
        }), activity.getString(R.string.sort_by));
    }

    public static int getPinedItemCount(String branch) {
        int count = 0;
        List<DataItem> list = getList(branch);
        if (list == null || list.isEmpty()) return 0;
        for (DataItem item : list) {
            if (item.isPin()) count++;
        }
        return count;
    }

    public static boolean canMoveUp(Context context, String branch, String vmId) {
        if (new DatabaseSettingsData(context).sortBy() != DatabaseConfigs.SORT_BY_DEFAULT) return false;

        ArrayList<DataItem> list = getSortedList(context, branch);
        if (list == null || list.isEmpty()) return false;
        int position = DatabaseManager.getPosition(list, vmId);
        if (position == NO_POSITION) return false;
        return position > 0 && (list.get(position).isPin() == list.get(position - 1).isPin()) && (list.get(position).isFolder() == list.get(position - 1).isFolder());
    }

    public static boolean canMoveDown(Context context, String branch, String vmId) {
        if (new DatabaseSettingsData(context).sortBy() != DatabaseConfigs.SORT_BY_DEFAULT) return false;

        ArrayList<DataItem> list = getSortedList(context, branch);
        if (list == null || list.isEmpty()) return false;
        int position = DatabaseManager.getPosition(list, vmId);
        if (position == NO_POSITION) return false;
        return position < list.size() - 1 && (list.get(position).isPin() == list.get(position + 1).isPin()) && (list.get(position).isFolder() == list.get(position + 1).isFolder());
    }

    public static boolean moveUp(Context context, String branch, String vmId) {
        if (!canMoveUp(context, branch, vmId)) return false;

        ArrayList<DataItem> list = getList(branch);
        if (list == null || list.isEmpty()) return false;

        int position = DatabaseManager.getPosition(list, vmId);
        if (position == NO_POSITION) return false;

        ArrayList<DataItem> sortedList = getSortedList(context, list);
        if (sortedList == null || sortedList.isEmpty()) return false;

        int positionSorted = DatabaseManager.getPosition(sortedList, vmId);
        if (positionSorted == NO_POSITION) return false;

        if (positionSorted - 1 < 0) return false;
        String previousItemId = sortedList.get(positionSorted - 1).getId();
        if (!IdManager.isValid(previousItemId)) return false;

        int newPosition = DatabaseManager.getPosition(list, previousItemId);
        if (newPosition == NO_POSITION) return false;

        DataItem item = list.get(position);
        list.remove(position);

        if (position < newPosition) {
            newPosition--;
        }

        list.add(newPosition, item);

        return IOFileUtils.writeString(ElephantConfigs.DATABASE_TREE_FOLDER, branch + ".json", new Gson().toJson(list));
    }

    public static boolean moveDown(Context context, String branch, String vmId) {
        if (!canMoveDown(context, branch, vmId)) return false;

        ArrayList<DataItem> list = getList(branch);
        if (list == null || list.isEmpty()) return false;

        int position = DatabaseManager.getPosition(list, vmId);
        if (position == NO_POSITION) return false;

        ArrayList<DataItem> sortedList = getSortedList(context, list);
        if (sortedList == null || sortedList.isEmpty()) return false;

        int positionSorted = DatabaseManager.getPosition(sortedList, vmId);
        if (positionSorted == NO_POSITION) return false;

        if (positionSorted + 1 >= sortedList.size()) return false;
        String nextItemId = sortedList.get(positionSorted + 1).getId();
        if (!IdManager.isValid(nextItemId)) return false;

        int newPosition = DatabaseManager.getPosition(list, nextItemId);
        if (newPosition == NO_POSITION) return false;

        DataItem item = list.get(position);
        list.remove(position);

        if (position > newPosition) {
            newPosition++;
        }

        list.add(newPosition, item);

        return IOFileUtils.writeString(ElephantConfigs.DATABASE_TREE_FOLDER, branch + ".json", new Gson().toJson(list));
    }

    public static boolean saveThumbnail(String branch) {
        return IOFileUtils.move(getTempThumbnailPath(branch), getThumbnailPath(branch));
    }

    public static String getThumbnailPath(String branch) {
        IOFileUtils.makeDirectory(ElephantConfigs.DATABASE_TREE_THUMBNAIL_FOLDER);
        return ElephantConfigs.DATABASE_TREE_THUMBNAIL_FOLDER + branch + ".png";
    }

    public static String getTempThumbnailPath(String branch) {
        IOFileUtils.makeDirectory(ElephantConfigs.DATABASE_TREE_THUMBNAIL_FOLDER);
        return ElephantConfigs.DATABASE_TREE_THUMBNAIL_FOLDER + TEMP_SUFFIX + branch + ".png";
    }

    public static void quickCleanUp() {
        File thumbnailDir = new File(ElephantConfigs.DATABASE_TREE_THUMBNAIL_FOLDER);
        if (thumbnailDir.listFiles() == null) return;
        for (File file : Objects.requireNonNull(thumbnailDir.listFiles())) {
            if (file.getName().startsWith(TEMP_SUFFIX)) {
                file.delete();
            }
        }
    }

    public static boolean createBackup(String branch) {
        IOFileUtils.makeDirectory(ElephantConfigs.DATABASE_TREE_BACKUP_FOLDER);
        return IOFileUtils.copyFile(getBranchPath(branch), ElephantConfigs.DATABASE_TREE_BACKUP_FOLDER);
    }
}
