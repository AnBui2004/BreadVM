package com.anbui.elephant.database;

import com.anbui.elephant.ElephantConfigs;
import com.anbui.elephant.database.bread.DataItem;
import com.anbui.elephant.utils.IOFileUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DatabaseFixer {
    public static boolean needRebuild() {
        return DatabaseManager.read(ElephantConfigs.DATABASE_FILE) == null;
    }

    public static boolean needRebuild(String branch) {
        String finalBranch = (branch == null || branch.isEmpty()) ? DatabaseTree.MAIN_BRANCH : branch;
        return DatabaseManager.read(ElephantConfigs.DATABASE_FILE) == null || finalBranch.equals(DatabaseTree.MAIN_BRANCH);
    }

    public static int fix(String branch) {
        String finalBranch = (branch == null || branch.isEmpty()) ? DatabaseTree.MAIN_BRANCH : branch;

        File[] listBranchFiles = new File(ElephantConfigs.DATABASE_TREE_FOLDER).listFiles();

        if (listBranchFiles == null || listBranchFiles.length == 0)
            if (DataCoordinationCenter.check()) {
                DatabaseTree.createBackup(DatabaseTree.MAIN_BRANCH);
                return IOFileUtils.copy(ElephantConfigs.DATABASE_FILE, DatabaseTree.getBranchPath()) ? DatabaseTree.getList().size() : -1;
            }

        int branches = 0;
        for (File file : listBranchFiles) {
            if (file.isFile() && file.getName().endsWith(".json"))
                branches++;
        }

        if (branches == 0 || (branches == 1 && finalBranch.equals(DatabaseTree.MAIN_BRANCH)))
            if (DataCoordinationCenter.check()) {
                DatabaseTree.createBackup(DatabaseTree.MAIN_BRANCH);
                return IOFileUtils.copy(ElephantConfigs.DATABASE_FILE, DatabaseTree.getBranchPath()) ? DatabaseTree.getList().size() : -1;
            }

        Set<String> availableIds = new HashSet<>();
        for (File file : listBranchFiles) {
            if (file.isFile() && file.getName().endsWith(".json") && !file.getName().equals(finalBranch + ".json")) {
                if (DatabaseManager.read(file.getAbsolutePath()) != null) {
                    ArrayList<DataItem> getVmList = DatabaseTree.getList(file.getName().replace(".json", ""));
                    if (getVmList != null && !getVmList.isEmpty())
                        for (DataItem vm : getVmList)
                            availableIds.add(vm.getId());
                } else {
                    String rawData = IOFileUtils.read(file.getAbsolutePath());
                    if (rawData != null) {
                        Matcher matcher = Pattern.compile("\"vmID\"\\s*:\\s*\"(.*?)\"").matcher(rawData);
                        while (matcher.find()) {
                            availableIds.add(matcher.group(1));
                        }
                    }
                }
            }
        }

        if (availableIds.isEmpty()) return -1;

        if (!IOFileUtils.writeString(ElephantConfigs.DATABASE_TREE_FOLDER, finalBranch + ".json", "[]")) return -1;

        for (File file : listBranchFiles) {
            if (file.isFile() && file.getName().endsWith(".json") && !file.getName().equals(finalBranch + ".json")) {
                String branchId = file.getName().replace(".json", "");
                if (!finalBranch.equals(branchId) && !availableIds.contains(branchId) && IdManager.isValid(branchId)) {
                    DatabaseTree.createBranch(finalBranch, branchId);
                }
            }
        }

        List<DataItem> dataBase = DatabaseManager.read(ElephantConfigs.DATABASE_FILE);
        if (dataBase == null || dataBase.isEmpty()) return -1;

        for (DataItem vm : dataBase) {
            if (!availableIds.contains(vm.getId())) {
                DatabaseTree.add(finalBranch, vm);
            }
        }

        return DatabaseManager.read(DatabaseTree.getBranchPath(finalBranch)) != null ? DatabaseTree.getList(finalBranch).size() : -1;
    }
}
