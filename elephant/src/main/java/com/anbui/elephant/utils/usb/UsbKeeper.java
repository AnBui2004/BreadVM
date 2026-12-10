package com.anbui.elephant.utils.usb;

import android.hardware.usb.UsbDeviceConnection;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class UsbKeeper {

    private static final ConcurrentMap<String, UsbDeviceConnection> connections =
            new ConcurrentHashMap<>();

    private UsbKeeper() {
    }

    public static void hold(
            String vmID,
            UsbDeviceConnection connection
    ) {
        if (vmID == null || connection == null) {
            return;
        }

        UsbDeviceConnection old = connections.put(vmID, connection);

        if (old != null && old != connection) {
            old.close();
        }
    }

    public static UsbDeviceConnection get(String vmID) {
        return connections.get(vmID);
    }

    public static boolean contains(String vmID) {
        return connections.containsKey(vmID);
    }

    public static void release(String vmID) {
        UsbDeviceConnection connection = connections.remove(vmID);

        if (connection != null) {
            connection.close();
        }
    }

    public static void release() {
        for (UsbDeviceConnection connection : connections.values()) {
            if (connection != null) connection.close();
        }

        connections.clear();
    }
}
