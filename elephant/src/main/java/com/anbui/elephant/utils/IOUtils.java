package com.anbui.elephant.utils;

public class IOUtils {
    public static byte[] getBuffer() {
        return new byte[64 * 1024];
    }

    public static byte[] getBuffer(long size) {
        long sizeMb = size / (1024 * 1024);

        if (sizeMb < 10)
            return new byte[8 * 1024];

        if (sizeMb < 25)
            return new byte[16 * 1024];

        if (sizeMb < 50)
            return new byte[32 * 1024];

        if (sizeMb < 100)
            return new byte[64 * 1024];

        return new byte[128 * 1024];
    }
}
