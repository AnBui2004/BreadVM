package com.anbui.elephant.zipper;

import static android.os.Build.VERSION.SDK_INT;

import android.content.Context;
import android.net.Uri;
import android.os.Build;

import androidx.annotation.NonNull;

import com.anbui.elephant.log.LogPrinter;
import com.anbui.elephant.utils.DeviceUtils;
import com.anbui.elephant.utils.IOFileUtils;
import com.anbui.elephant.utils.IOUtils;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Enumeration;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import dalvik.system.ZipPathValidator;

public class Zipper {
    final String TAG = "Zipper";
    Context context;

    ZipperCallback callback;

    public interface ZipperCallback {
        void onChecking();
        void onProgress(long total, long processed, int progress);
        void onCompleted();
        void onCancelled();
        void onFailed(Exception exception);
    }

    public Zipper(Context context, ZipperCallback callback) {
        this.context = context;
        this.callback = callback;
    }

    boolean isBreak;
    
    public void breakNow() {
        isBreak = true;
    }

    boolean isCheckBeforeExtract;

    public void setCheckBeforeExtract(boolean isEnabled) {
        isCheckBeforeExtract = isEnabled;
    }

    boolean isCalculateSizeBeforeExtract;

    public void setCalculateSizeBeforeExtract(boolean isEnabled) {
        isCalculateSizeBeforeExtract = isEnabled;
    }

    boolean isCyclicRedundancyCheck;

    public void setCyclicRedundancyCheck(boolean isEnabled) {
        isCyclicRedundancyCheck = isEnabled;
    }

    public void extract(
            String fileZip,
            String destDir
    ) {
        isBreak = false;

        if (isCheckBeforeExtract) {
            if (callback != null) callback.onChecking();
            if (isZipFileCorrupted(fileZip)) {
                if (callback != null) callback.onFailed(new Exception("File corrupted: " + fileZip));
                return;
            }

            if (isBreak) {
                callback.onCancelled();
                return;
            }
        }

        try {
            File outdir = new File(destDir);
            if (!outdir.exists())
                if (!outdir.mkdirs()) {
                    callback.onFailed(new Exception("Failed to create parent directory: " + outdir));
                    return;
                }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ZipPathValidator.setCallback(new ZipPathValidator.Callback() {
                    @Override
                    public void onZipEntryAccess(@NonNull String path) {
                        // No action is needed, as isAllowExtract has already handled this.
                        // This is simply to avoid misunderstandings when a filename starts with "/", which would otherwise throw a "ZipException: Invalid zip entry path".
                    }
                });
            }

            long totalSize = 0;
            ZipFile zipFile = new ZipFile(fileZip);
            Enumeration<? extends ZipEntry> entries = zipFile.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                totalSize += entry.getSize();
            }
            zipFile.close();

            long extractedSize = 0;

            ZipInputStream zin = new ZipInputStream(new FileInputStream(fileZip));
            ZipEntry entry;
            byte[] buffer = IOUtils.getBuffer(zipFile.size());

            while ((entry = zin.getNextEntry()) != null) {
                if (isBreak) {
                    zin.close();
                    break;
                }

                if (ZipperUtils.isSafeToExtract(entry, destDir)) {
                    File newFile = new File(outdir, entry.getName());

                    if (entry.isDirectory()) {
                        if (!newFile.isDirectory() && !newFile.mkdirs())
                            throw new Exception("Failed to create directory: " + newFile.getAbsolutePath());
                        continue;
                    }

                    if (newFile.getParentFile() == null)
                        throw new Exception("Failed to get parent directory");

                    if (!newFile.getParentFile().isDirectory() && !newFile.getParentFile().mkdirs())
                        throw new Exception("Failed to create parent directory: " + newFile.getParent());

                    try (FileOutputStream fos = new FileOutputStream(newFile)) {
                        int len;
                        long fileExtracted = 0;

                        long lastProgress = -1;
                        while ((len = zin.read(buffer)) > 0) {
                            if (isBreak) {
                                zin.close();
                                IOFileUtils.delete(destDir);
                                break;
                            }

                            fos.write(buffer, 0, len);
                            fileExtracted += len;
                            extractedSize += len;

                            int progress = (int) ((totalSize > 0) ? (extractedSize * 100 / totalSize) : 0);
                            progress = Math.min(progress, 100);

                            if (progress > lastProgress)
                                if (callback != null) callback.onProgress(totalSize, extractedSize, progress);
                        }

                        if (isBreak) {
                            break;
                        } else {
                            zin.closeEntry();
                        }
                    }
                }
            }
            zin.close();

            if (isBreak) {
                IOFileUtils.delete(destDir);
                callback.onCancelled();
            } else {
                callback.onCompleted();
            }
        } catch (Exception e) {
            LogPrinter.print(TAG, "extract: ", e);
            IOFileUtils.delete(destDir);
            if (callback != null) {
                if (isBreak) {
                    callback.onCancelled();
                } else {
                    callback.onFailed(e);
                }
            }
        } finally {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ZipPathValidator.clearCallback();
            }
        }
    }

    public void extract(
            Uri fileZip,
            String destDir
    ) {
        isBreak = false;

        try {
            File outdir = new File(destDir);
            if (!outdir.exists())
                if (!outdir.mkdirs())
                    throw new Exception("Failed to create directory: " + outdir.getAbsolutePath());

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ZipPathValidator.setCallback(new ZipPathValidator.Callback() {
                    @Override
                    public void onZipEntryAccess(@NonNull String path) {
                        // No action is needed, as isAllowExtract has already handled this.
                        // This is simply to avoid misunderstandings when a filename starts with "/", which would otherwise throw a "ZipException: Invalid zip entry path".
                    }
                });
            }

            long totalSize = 0;

            boolean sizeCalculation;

            if (isCheckBeforeExtract) {
                // >7GB
                sizeCalculation = SDK_INT < 31 && DeviceUtils.totalMemoryCapacity(context) > 7L * 1024 * 1024 * 1024;
            } else {
                sizeCalculation = false;
            }

            //Can be skipped as it may not get the size and is time-consuming.
            if (sizeCalculation) {
                try (InputStream inputStream = context.getContentResolver().openInputStream(fileZip)) {
                    ZipInputStream sizeCounter = new ZipInputStream(new BufferedInputStream(inputStream));
                    ZipEntry e;
                    while ((e = sizeCounter.getNextEntry()) != null) {
                        if (isBreak) break;
                        if (ZipperUtils.isSafeToExtract(e, destDir)) {
                            if (!e.isDirectory() && e.getSize() > 0)
                                totalSize += e.getSize();
                        }
                    }
                    //sizeCounter also closes the inputstream
                    sizeCounter.close();

                    if (isBreak) {
                        if (callback != null)
                            callback.onCancelled();
                        return;
                    }
                } catch (Exception ignored) {
                    totalSize = -1;
                }
            } else {
                totalSize = -1;
            }

            long extractedSize = 0;

            try (InputStream inputStream2 = context.getContentResolver().openInputStream(fileZip);
                 ZipInputStream zin = new ZipInputStream(new BufferedInputStream(inputStream2))) {
                ZipEntry entry;
                byte[] buffer;

                if (totalSize > 0) {
                    buffer = IOUtils.getBuffer(totalSize);
                } else {
                    buffer = IOUtils.getBuffer();
                }

                while ((entry = zin.getNextEntry()) != null) {
                    if (!ZipperUtils.isSafeToExtract(entry, destDir))
                        continue;

                    File newFile = new File(outdir, entry.getName());

                    if (entry.isDirectory()) {
                        if (!newFile.isDirectory() && !newFile.exists() && !newFile.mkdirs())
                            throw new Exception("Failed to create directory: " + newFile.getAbsolutePath());
                        continue;
                    }

                    if (newFile.getParentFile() == null)
                        throw new Exception("Failed to get parent directory");

                    if (!newFile.getParentFile().isDirectory() && !newFile.getParentFile().mkdirs())
                        throw new Exception("Failed to create parent directory: " + newFile.getParent());

                    try (FileOutputStream fos = new FileOutputStream(newFile)) {
                        int len;
                        long fileExtracted = 0;

                        long lastProgress = -1;
                        while ((len = zin.read(buffer)) > 0) {
                            if (isBreak) break;

                            fos.write(buffer, 0, len);
                            fileExtracted += len;
                            extractedSize += len;
                            if (totalSize > 0) {
                                int progress = (int) ((extractedSize / (double) totalSize) * 100);
                                progress = Math.min(progress, 100);

                                if (progress > lastProgress) {
                                    lastProgress = progress;
                                    if (callback != null) callback.onProgress(totalSize, extractedSize, progress);
                                }
                            } else {
                                if (extractedSize > lastProgress + (1024 * 1024) || lastProgress < 1) {
                                    lastProgress = extractedSize;
                                    if (callback != null) callback.onProgress(totalSize, extractedSize, -1);
                                }
                            }
                        }

                        if (isBreak) {
                            break;
                        } else {
                            zin.closeEntry();
                        }
                    }
                }
            }

            if (isBreak) {
                IOFileUtils.delete(destDir);
                if (callback != null) callback.onCancelled();
            } else {
                if (callback != null) callback.onCompleted();
            }
        } catch (Exception e) {
            LogPrinter.print(TAG, "extract: ", e);
            IOFileUtils.delete(destDir);
            if (callback != null) {
                if (isBreak) {
                    callback.onCancelled();
                } else {
                    callback.onFailed(e);
                }
            }
        } finally {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ZipPathValidator.clearCallback();
            }
        }
    }

    public boolean isZipFileCorrupted(String path) {
        try (ZipFile zip = new ZipFile(path)) {

            Enumeration<? extends ZipEntry> entries = zip.entries();
            byte[] buffer = IOUtils.getBuffer(zip.size());

            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();

                try (InputStream is = zip.getInputStream(entry)) {
                    while (is.read(buffer) != -1) {
                        if (isBreak) {
                            if (callback != null) callback.onCancelled();
                            throw new Exception("Cancelled");
                        }
                    }
                }
            }

            return false;
        } catch (Exception e) {
            return true;
        }
    }

    public void compress(
            String[] filePaths,
            String outputZip
    ) {
        try {
            try (FileOutputStream fos = new FileOutputStream(outputZip);
                 ZipOutputStream zos = new ZipOutputStream(fos)) {

                compressCore(filePaths, zos, outputZip);
            }
            if (isBreak) {
                if (callback != null) callback.onCancelled();
            } else {
                if (callback != null) callback.onCompleted();
            }
        } catch (Exception e) {
            LogPrinter.print(TAG, "compress: ", e);
            if (callback != null) {
                if (isBreak) {
                    callback.onCancelled();
                } else {
                    callback.onFailed(e);
                }
            }
        }
    }

    public void compress(
            String[] filePaths,
            Uri outputZip
    ) {
        try {
            try (OutputStream os = context.getContentResolver().openOutputStream(outputZip);
                 ZipOutputStream zos = new ZipOutputStream(os)) {

                compressCore(filePaths, zos, outputZip);
            }
            if (isBreak) {
                if (callback != null) callback.onCancelled();
            } else {
                if (callback != null) callback.onCompleted();
            }
        } catch (Exception e) {
            LogPrinter.print(TAG, "compress: ", e);
            if (callback != null) {
                if (isBreak) {
                    callback.onCancelled();
                } else {
                    callback.onFailed(e);
                }
            }
        }
    }

    public void compressCore(
            String[] filePaths,
            ZipOutputStream zos,
            Object destFile) throws Exception {

        isBreak = false;

        long totalBytes = 0;
        for (String path : filePaths) {
            File f = new File(path);
            if (f.isFile()) totalBytes += f.length();
        }

        long bytesWritten = 0;
        byte[] buffer;

        for (String filePath : filePaths) {
            if (isBreak) break;

            File file = new File(filePath);
            long size = file.length();
            long crc = calculateCrc(file);

            try (FileInputStream fis = new FileInputStream(file)) {
                ZipEntry entry = new ZipEntry(file.getName());

                entry.setMethod(ZipEntry.DEFLATED);
                entry.setSize(size);

                if (isCyclicRedundancyCheck)
                    entry.setCrc(crc);

                zos.putNextEntry(entry);

                buffer = IOUtils.getBuffer(size);

                int len;
                long lastProgress = -1;
                while ((len = fis.read(buffer)) != -1) {
                    if (isBreak) break;

                    zos.write(buffer, 0, len);
                    bytesWritten += len;

                    int progress = (int) ((bytesWritten * 100L) / totalBytes);
                    progress = Math.min(progress, 100);

                    if (progress > lastProgress) {
                        lastProgress = progress;
                        if (callback != null) callback.onProgress(totalBytes, bytesWritten, progress);
                    }
                }

                if (isBreak) break;
                zos.closeEntry();
            }
        }

        if (isBreak) {
            if (destFile != null) {
                if (destFile instanceof Uri uri) {
                    IOFileUtils.delete(context, uri);
                } else {
                    IOFileUtils.delete(destFile.toString());
                }
            }
        }
    }

    long calculateCrc(File file) throws IOException {
        CRC32 crc = new CRC32();
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] buffer = IOUtils.getBuffer(file.length());
            int len;
            while ((len = fis.read(buffer)) > 0) {
                if (isBreak) {
                    if (callback != null) callback.onCancelled();
                    throw new IOException("Cancelled");
                }
                crc.update(buffer, 0, len);
            }
        }
        return crc.getValue();
    }
}