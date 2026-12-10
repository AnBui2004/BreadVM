package com.anbui.elephant.utils;

import androidx.annotation.NonNull;

import com.anbui.elephant.file.FormatManager;

import java.io.File;

public class FileFinder {
    public static String quickDiskFile(@NonNull String path) {
        if (!path.isEmpty()) {
            File file = new File(path);
            if (file.listFiles() == null) return null;
            for (File f : file.listFiles()) {
                if (FormatManager.isHardDriveFileFormat(f.getName()))
                    return f.getAbsolutePath();
            }
        }
        return null;
    }

    public static String quickOpticalFile(@NonNull String path) {
        if (!path.isEmpty()) {
            File file = new File(path);
            if (file.listFiles() == null) return null;
            for (File f : file.listFiles()) {
                if (FormatManager.isOpticalFileFormat(f.getName()))
                    return f.getAbsolutePath();
            }
        }
        return null;
    }
}
