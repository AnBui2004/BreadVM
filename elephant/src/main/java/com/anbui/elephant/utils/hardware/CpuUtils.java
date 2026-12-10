package com.anbui.elephant.utils.hardware;

public class CpuUtils {
    static {
        System.loadLibrary("elephant_native_helper");
    }

    public native int getCpuCores();
    public native int getActiveCpuCores();
    public native int getCpuThreads();
    public native int check64Bit();

    public boolean is64Bit() {
        return check64Bit() == 1;
    }
}
