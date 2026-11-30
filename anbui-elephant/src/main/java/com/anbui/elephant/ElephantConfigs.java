package com.anbui.elephant;

public class ElephantConfigs {
    public static int ANIMATION_DURATION = 200;

    public static String DATABASE_FOLDER;
    public static String DATABASE_TREE_FOLDER;
    public static String DATABASE_TREE_BACKUP_FOLDER;
    public static String DATABASE_TREE_THUMBNAIL_FOLDER;
    public static String DATABASE_FILE;

    public static boolean isInitialized() {
        return DATABASE_TREE_THUMBNAIL_FOLDER != null && DATABASE_FILE != null;
    }

    public static void setDatabaseFolder(String path) {
        DATABASE_FOLDER = path;
        DATABASE_TREE_FOLDER = path + "/tree/";
        DATABASE_TREE_BACKUP_FOLDER = DATABASE_TREE_FOLDER + "/.backup/";
        DATABASE_TREE_THUMBNAIL_FOLDER = DATABASE_TREE_FOLDER + "/.thumbnail/";
    }

    public static void setDatabaseFile(String path) {
        DATABASE_FILE = path;
    }
}
