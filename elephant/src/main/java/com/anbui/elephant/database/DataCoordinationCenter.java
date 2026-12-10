package com.anbui.elephant.database;

import com.anbui.elephant.ElephantConfigs;
import com.anbui.elephant.database.bread.DataItem;
import com.anbui.elephant.utils.IOFileUtils;

import java.util.ArrayList;

public class DataCoordinationCenter {
    public static boolean check() {
        return DatabaseManager.read(ElephantConfigs.DATABASE_FILE) != null;
    }

    public static boolean check(String branch) {
        return DatabaseManager.read(ElephantConfigs.DATABASE_FILE) != null
                && DatabaseManager.read(DatabaseTree.getBranchPath(branch)) != null;
    }

    public static ArrayList<DataItem> get() {
        return DatabaseManager.read(ElephantConfigs.DATABASE_FILE);
    }

    public static String getRaw() {
        return IOFileUtils.read(ElephantConfigs.DATABASE_FILE);
    }

    public static DataItem get(String id) {
        for (DataItem item : get()) {
            if (item.getId().equals(id))
                return item;
        }

        return null;
    }

    public boolean write(ArrayList<DataItem> list) {
        if (list == null) return false;
        return DatabaseManager.write(ElephantConfigs.DATABASE_FILE, list);
    }

    public static boolean add(String branch, DataItem item) {
        if (item == null || item.getId() == null || item.getId().isEmpty()) return false;
        long now = System.currentTimeMillis();
        item.setCreated(now);
        item.setEdited(now);
        return DatabaseManager.add(ElephantConfigs.DATABASE_FILE, item, true) && DatabaseTree.add(branch, item);
    }

    public static boolean edit(String branch, DataItem item) {
        if (item == null || item.getId() == null || item.getId().isEmpty()) return false;
        item.setEdited(System.currentTimeMillis());
        return DatabaseManager.set(ElephantConfigs.DATABASE_FILE, item, true) && DatabaseTree.edit(branch, item);
    }

    public static boolean delete(String branch, String vmId) {
        if (vmId == null || vmId.isEmpty()) return false;
        return DatabaseManager.delete(ElephantConfigs.DATABASE_FILE, vmId) && DatabaseTree.delete(branch, vmId);
    }

    public static boolean delete(String branch, int position) {
        ArrayList<DataItem> listBranch = DatabaseTree.getList(branch);

        if (
                listBranch == null
                        || listBranch.get(position) == null
                        || listBranch.get(position).getId() == null
                        || listBranch.get(position).getId().isEmpty()
        )
            return false;

        return delete(branch, listBranch.get(position).getId());
    }

    public static boolean isItemExist(String vmId) {
        return DatabaseManager.isExist(ElephantConfigs.DATABASE_FILE, vmId);
    }

    public static int getPosition(String vmId) {
        return DatabaseManager.getPosition(ElephantConfigs.DATABASE_FILE, vmId);
    }
}
