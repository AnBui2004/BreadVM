package com.anbui.elephant.utils.hardware;

public class GpuUtils {
    static {
        System.loadLibrary("elephant_native_helper");
    }

    public native boolean isAdreno();
}
