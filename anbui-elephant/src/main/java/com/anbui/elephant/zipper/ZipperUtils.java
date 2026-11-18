package com.anbui.elephant.zipper;

import com.anbui.elephant.log.LogPrinter;

import java.io.File;
import java.io.IOException;
import java.util.zip.ZipEntry;

public class ZipperUtils {
    static final String TAG = "ZipperUtils";

    public static boolean isSafeToExtract(ZipEntry entry, String targetDir) throws IOException {
        String entryName = entry.getName();

        File destDir = new File(targetDir);
        File outFile = new File(destDir, entryName);

        String destPath = destDir.getCanonicalPath();
        String outPath  = outFile.getCanonicalPath();

        if (!outPath.startsWith(destPath + File.separator)) {
            LogPrinter.print(TAG, "ZipSlip detected: " + entryName);
            return false;
        }
        return true;
    }
}
