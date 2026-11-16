package com.anbui.elephant.utils;

import java.util.Locale;

public class TextUtils {
    public static String getFormatSizeMB(long mb) {
        if (mb < 1024) {
            return mb + " MB";
        } else {
            double gb = mb / 1024.0;
            return String.format(Locale.US, "%.2f GB", gb);
        }
    }

    public static String getFromHash(byte[] md5Bytes) {
        String returnVal = "";
        for (byte md5Byte : md5Bytes) {
            returnVal += Integer.toString((md5Byte & 0xff) + 0x100, 16).substring(1);
        }
        return returnVal.toLowerCase();
    }
}
