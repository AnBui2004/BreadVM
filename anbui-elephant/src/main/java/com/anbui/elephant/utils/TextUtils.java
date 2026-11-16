package com.anbui.elephant.utils;

public class TextUtils {
    public static String getFromHash(byte[] md5Bytes) {
        String returnVal = "";
        for (byte md5Byte : md5Bytes) {
            returnVal += Integer.toString((md5Byte & 0xff) + 0x100, 16).substring(1);
        }
        return returnVal.toLowerCase();
    }
}
