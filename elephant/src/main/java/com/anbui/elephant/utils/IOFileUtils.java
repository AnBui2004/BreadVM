package com.anbui.elephant.utils;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.system.ErrnoException;
import android.system.Os;
import android.util.Log;

import androidx.core.content.FileProvider;
import androidx.documentfile.provider.DocumentFile;

import com.anbui.elephant.file.FilePickerDialog;
import com.anbui.elephant.log.LogPrinter;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;

public class IOFileUtils {
    static final String TAG = "IOFileUtils";

    // Write

    public static boolean makeDirectory(String path) {
        File dir = new File(path);
        if (!dir.exists()) {
            return dir.mkdirs();
        }
        return true;
    }

    public static boolean symlink(String targetPath, String linkPath) {
        File target = new File(targetPath);
        File linkFile = new File(linkPath);

        if (target.exists()) {
            if (linkFile.exists() && !linkFile.delete()) return false;
            try {
                Os.symlink(target.getAbsolutePath(), linkFile.getAbsolutePath());
                Log.d(TAG, "Symlink: " + linkFile.getAbsolutePath() + " → " + target.getAbsolutePath());
            } catch (ErrnoException e) {
                Log.e(TAG, "Symlink failed: " + e.getMessage());
                return false;
            }
        } else {
            return false;
        }

        return true;
    }

    public static boolean rename(String path, String newName) {
        if (!exists(path) || newName.isEmpty()) return false;
        String parent = new File(path).getParent();
        if (parent == null) return false;
        return move(path, parent + "/" + newName);
    }

    public static boolean writeString(String parentPath, String file, String data) {
        return writeString(new File(parentPath, file).getAbsolutePath(), data);
    }

    public static boolean writeString(String path, String data) {
        File file = new File(path);
        if (!makeDirectory(file.getParent())) return false;

        if (Build.VERSION.SDK_INT_FULL >= Build.VERSION_CODES_FULL.BAKLAVA_1) {
            try {
                Files.writeString(Paths.get(path), data, StandardCharsets.UTF_8);
                return true;
            } catch (IOException e) {
                return false;
            }
        } else {
            try {
                FileOutputStream fileOutStream = new FileOutputStream(file);
                OutputStreamWriter outputWriter = new OutputStreamWriter(fileOutStream);
                outputWriter.write(data);
                outputWriter.close();
                return true;
            } catch (Exception e) {
                return false;
            }
        }
    }

    // Read

    public static String read(String path) {
        if (Build.VERSION.SDK_INT_FULL >= Build.VERSION_CODES_FULL.BAKLAVA_1) {
            try {
                return Files.readString(Paths.get(path), StandardCharsets.UTF_8);
            } catch (IOException e) {
                return null;
            }
        } else {
            File file = new File(path);
            if (!file.exists()) return null;
            if (file.length() == 0) return "";
            try {
                byte[] bytes = new byte[(int) file.length()];

                FileInputStream in = new FileInputStream(file);
                try {
                    in.read(bytes);
                } finally {
                    in.close();
                }

                return new String(bytes);
            } catch (Exception e) {
                return null;
            }
        }
    }

    // Check

    public static boolean exists(String filePath) {
        return new File(filePath.replace("\n", "")).exists();
    }

    public static boolean isValidName(String name) {
        return !name.isEmpty() && !name.matches(".*[\\\\/:*?\"<>|\\x00-\\x1F].*");
    }

    public static String getValidName(String name) {
        if (isValidName(name)) return name;
        return  name.replaceAll("[^a-zA-Z0-9 .()]", "");
    }

    public static String getUniquePath(String path) {
        if (!exists(path)) return path;
        File parentFile = new File(path).getParentFile();
        String parent = parentFile != null ? parentFile.getAbsolutePath() + "/" : "";
        String name = new File(path).getName();
        int prefix = 0;
        String newPath = "";
        while (newPath.isEmpty() || exists(newPath)) {
            prefix++;
            newPath = parent + (name.contains(".") && name.indexOf(".") > 0 ? name.substring(0, name.indexOf(".")) + " (" + prefix + ")" + name.substring(name.indexOf(".")) : name + " (" + prefix + ")");
        }

        return newPath;
    }

    public static String getMd5(String filePath) {
        try (InputStream inputStream = new FileInputStream(filePath)) {
            byte[] buffer = IOUtils.getBuffer(new File(filePath).length());
            MessageDigest digest = MessageDigest.getInstance("MD5");
            int numRead = 0;
            while (numRead != -1) {
                numRead = inputStream.read(buffer);
                if (numRead > 0)
                    digest.update(buffer, 0, numRead);
            }
            byte[] md5Bytes = digest.digest();
            return TextUtils.getFromHash(md5Bytes);
        } catch (Exception e) {
            return null;
        }
    }

    // Copy

    public static void copy(Context context, Uri sourceUri, String destFile) throws IOException {

        if (!makeDirectory(new File(destFile).getParent()))
            throw new IOException("Failed to create directory: " + destFile);

        try (InputStream inputStream = context.getContentResolver().openInputStream(sourceUri);
             OutputStream outputStream = new FileOutputStream(destFile)) {
            byte[] buffer = IOUtils.getBuffer();
            int bytesRead;
            while (true) {
                assert inputStream != null;
                if ((bytesRead = inputStream.read(buffer)) == -1) break;
                outputStream.write(buffer, 0, bytesRead);
            }

            outputStream.flush();
        }
    }

    public static void copy(
            Context context,
            String sourcePath,
            Uri uri
    ) throws Exception {

        // Streams must be closed for the write to be committed by the
        // document provider and to avoid leaking FDs on error paths.
        try (InputStream inputStream  = new FileInputStream(sourcePath);
             OutputStream outputStream = context.getContentResolver().openOutputStream(uri)) {
            byte[] buffer = IOUtils.getBuffer(new File(sourcePath).length());
            int bytesRead;
            if (outputStream == null) return;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }
            outputStream.flush();
        }
    }

    // Move

    public static boolean moveFile(String src, String dst) {
        makeDirectory(dst);
        return move(src, dst + "/" + new File(src).getName());
    }

    public static boolean move(String oldPath, String newPath) {
        if (!new File(oldPath).exists() || newPath.isEmpty()) return false;
        makeDirectory(new File(newPath).getParent());
        File src = new File(oldPath);
        File dst = new File(newPath);
        if (dst.getParentFile() == null || !dst.getParentFile().exists()) return false;
        LogPrinter.print(TAG, "move: " + oldPath + " to " + newPath);
        if (!src.renameTo(dst)) {
            try {
                LogPrinter.print(TAG, "move: Moving with copy and delete.");
                copy(new File(oldPath), new File(newPath));
                return delete(new File(oldPath));
            } catch (Exception e) {
                LogPrinter.print(TAG, "move: ", e);
                return false;
            }
        }
        return true;
    }

    public static boolean copy(String source, String destination) {
        try {
            copy(new File(source), new File(destination));
            return true;
        } catch (IOException ignored) {
            return false;
        }
    }

    public static void copy(File src, File dst) throws IOException {
        if (!src.exists()) return;
        if (src.isDirectory()) {
            if (!dst.exists())
                if(!dst.mkdirs())
                    throw new IOException("Failed to make parent directory");
            File[] files = src.listFiles();
            if (files != null) {
                for (File f : files) {
                    copy(f, new File(dst, f.getName()));
                }
            }
        } else {
            if (dst.getParentFile() != null && !dst.getParentFile().exists()) {
                makeDirectory(dst.getParent());
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Files.copy(src.toPath(), dst.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } else {
                FileInputStream inStream = new FileInputStream(src);
                FileOutputStream outStream = new FileOutputStream(dst);

                byte[] buffer = IOUtils.getBuffer(src.length());
                int length;
                while ((length = inStream.read(buffer))
                        > 0) {
                    outStream.write(buffer, 0, length);
                }

                inStream.close();
                outStream.close();
            }
        }
    }

    public static boolean copyFile(String filePath, String destFolderPath) {
        File file = new File(filePath);

        if (!file.exists()) return false;

        try {
            copy(file, new File(destFolderPath, file.getName()));
            return true;
        } catch (Exception ignored) {

        }

        return false;
    }

    public static boolean copyFile(String filePath, String destFolderPath, String newName) {
        File file = new File(filePath);

        if (!file.exists()) return false;

        try {
            copy(file, new File(destFolderPath, newName));
            return true;
        } catch (Exception ignored) {

        }

        return false;
    }

    // Delete

    public static boolean delete(String path) {
        try {
            return delete(new File(path));
        } catch (Exception ignored) {

        }

        return false;
    }

    public static boolean delete(File file) {
        if (!file.exists()) return true;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (Files.isSymbolicLink(file.toPath())) {
                try {
                    return Files.deleteIfExists(file.toPath());
                } catch (IOException e) {
                    return false;
                }
            }
        }

        if (file.isDirectory()) {
            String[] children = file.list();

            if (children == null) {
                LogPrinter.print(TAG, "delete: Try deleteFolderHard " + file);
                return deleteFolderHard(file);
            }

            for (int i = 0; i < children.length; i++) {
                File temp = new File(file, children[i]);
                delete(temp);
            }
        }
        boolean success = file.delete();
        if (!success) {
            LogPrinter.print(TAG, "delete: Try deleteFolderHard " + file);
            success = deleteFolderHard(file);
        }

        return success;
    }

    public static boolean deleteFolderHard(File target) {
        if (target == null) {
            return false;
        }
        List<String> cmd = Arrays.asList("rm", "-rf", target.getAbsolutePath());
        ProcessBuilder builder = new ProcessBuilder(cmd);
        try {
            Process process = builder.start();
            int code = process.waitFor();
            return code == 0;
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            return false;
        } catch (IOException ioe) {
            return false;
        }
    }

    public static boolean delete(Context context, Uri uri) {
        if (uri == null) return false;

        DocumentFile file = DocumentFile.fromSingleUri(context, uri);

        if (file.exists()) return file.delete();

        return false;
    }

    // Get

    public static String getName(Context context, Uri uri) {
        String result = null;
        Cursor cursor = null;

        try {
            cursor = context.getContentResolver().query(
                    uri,
                    null,
                    null,
                    null,
                    null
            );

            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                result = cursor.getString(nameIndex);
            }

            if (cursor != null) {
                cursor.close();
            }
        } catch (SecurityException | IllegalArgumentException ignored) {

        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        if (result == null) {
            String path = uri.getLastPathSegment();
            if (path != null) {
                int cut = path.lastIndexOf('/');
                result = cut != -1 ? path.substring(cut + 1) : path;
            }
        }

        return result;
    }

    public static String getPath(Context context, Uri uri) {
        String filePath = null;
        if ("content".equalsIgnoreCase(uri.getScheme())) {
            String[] projection = {MediaStore.Files.FileColumns.DATA};
            try (Cursor cursor = context.getContentResolver().query(uri, projection, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int index = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATA);
                    filePath = cursor.getString(index);
                }
            } catch (Exception e) {
                LogPrinter.print(TAG, "getFilePathFromUri", e);
            }
        } else if ("file".equalsIgnoreCase(uri.getScheme())) {
            filePath = uri.getPath();
        }
        return filePath;
    }

    public static void getList(String path, ArrayList<String> list) {
        File dir = new File(path);
        if (!dir.exists() || dir.isFile()) return;

        File[] listFiles = dir.listFiles();
        if (listFiles == null || listFiles.length <= 0) return;

        if (list == null) return;
        list.clear();
        for (File file : listFiles) {
            list.add(file.getAbsolutePath());
        }
    }

    // Size

    public static boolean isEmpty(String path) {
        File file = new File(path);

        if (file.isDirectory()) {
            File[] files = file.listFiles();
            return files != null && files.length == 0;
        }

        return file.length() == 0;
    }

    public static long getSize(String _path) {
        try {
            File file = new File(_path);
            if (!file.exists()) {
                return 0;
            }

            if (file.isDirectory()) {
                final List<File> dirs = new LinkedList<>();
                dirs.add(file);
                long totalSize = 0;
                while (!dirs.isEmpty()) {
                    final File dir = dirs.remove(0);
                    if (!dir.exists()) {
                        continue;
                    }
                    final File[] listFiles = dir.listFiles();
                    if (listFiles == null || listFiles.length == 0) {
                        continue;
                    }
                    for (final File child : listFiles) {
                        totalSize += child.length();
                        if (child.isDirectory()) {
                            dirs.add(child);
                        }
                    }
                }
                return totalSize;
            } else {
                return file.length();
            }
        } catch (Exception _e) {
            return 0;
        }
    }

    // Open

    public static boolean openFolder(Context context, String folderPath) {
        File folder = new File(folderPath);

        if (!folder.exists() || !folder.isDirectory() || folderPath.equals(Environment.getExternalStorageDirectory().toString())) {
            LogPrinter.print(TAG, "openFolder: Folder not found!");
            return false;
        }

        Uri uri;

        try {
            uri = FileProvider.getUriForFile(
                    context,
                    context.getPackageName() + ".provider",
                    folder
            );
        } catch (IllegalArgumentException e) {
            LogPrinter.print(TAG, "openFolder: Folder not found!", e);
            return false;
        }

        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, "resource/folder");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        try {
            context.startActivity(intent);
        } catch (Exception e) {
            if (context instanceof Activity activity) {
                FilePickerDialog filePickerDialog = new FilePickerDialog();
                filePickerDialog.setLockHome(true);
                filePickerDialog.browse(activity, folderPath);
            } else {
               return false;
            }

            LogPrinter.print(TAG, "openFolder: ", e);
        }

        return true;
    }
}
