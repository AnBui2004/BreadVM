package com.anbui.elephant.utils;

import java.util.Locale;
import java.util.Random;

public class TextUtils {
    public static boolean isNumberOnly(String content) {
        return content.matches("\\d+");
    }

    public static boolean isUnique(String content, String text) {
        return content.contains(text) && (content.indexOf(text) == content.lastIndexOf(text));
    }

    public static String randomALetter() {
        String addAdb;
        Random random = new Random();
        int randomAbc = random.nextInt(26);
        if (randomAbc == 0) {
            addAdb = "a";
        } else if (randomAbc == 1) {
            addAdb = "b";
        } else if (randomAbc == 2) {
            addAdb = "c";
        } else if (randomAbc == 3) {
            addAdb = "d";
        } else if (randomAbc == 4) {
            addAdb = "e";
        } else if (randomAbc == 5) {
            addAdb = "f";
        } else if (randomAbc == 6) {
            addAdb = "g";
        } else if (randomAbc == 7) {
            addAdb = "h";
        } else if (randomAbc == 8) {
            addAdb = "i";
        } else if (randomAbc == 9) {
            addAdb = "j";
        } else if (randomAbc == 10) {
            addAdb = "k";
        } else if (randomAbc == 11) {
            addAdb = "l";
        } else if (randomAbc == 12) {
            addAdb = "m";
        } else if (randomAbc == 13) {
            addAdb = "n";
        } else if (randomAbc == 14) {
            addAdb = "o";
        } else if (randomAbc == 15) {
            addAdb = "p";
        } else if (randomAbc == 16) {
            addAdb = "q";
        } else if (randomAbc == 17) {
            addAdb = "r";
        } else if (randomAbc == 18) {
            addAdb = "s";
        } else if (randomAbc == 19) {
            addAdb = "t";
        } else if (randomAbc == 20) {
            addAdb = "u";
        } else if (randomAbc == 21) {
            addAdb = "v";
        } else if (randomAbc == 22) {
            addAdb = "w";
        } else if (randomAbc == 23) {
            addAdb = "x";
        } else if (randomAbc == 24) {
            addAdb = "y";
        } else {
            addAdb = "z";
        }
        return addAdb;
    }

    public static String getFormatSize(long byteValue) {
        if (byteValue < 1024) return byteValue + " B";

        long kb = byteValue / 1024;
        if (kb < 1024)
            return kb + " KB";

        long mb = byteValue / 1048576;
        if (mb < 1024) {
            return mb + " MB";
        } else {
            double gb = mb / 1024f;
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

    public static boolean isHTML(String content) {
        return content.contains("<") && content.contains("</") && content.contains(">");
    }
}
