package com.anbui.elephant.utils.usb;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbDeviceConnection;
import android.hardware.usb.UsbManager;
import android.os.Build;

import androidx.core.content.ContextCompat;

public class UsbHelper {
    String ACTION_USB_PERMISSION;

    public interface UsbFdCallback {
        void onGranted(UsbDevice device, UsbDeviceConnection connection, int fd);
        void onDenied(UsbDevice device);
    }

    private final Context context;
    private final UsbManager usbManager;
    private UsbFdCallback callback;
    private UsbDeviceConnection connection;

    public UsbHelper(Context context) {
        this.context = context.getApplicationContext();
        this.usbManager = (UsbManager) context.getSystemService(Context.USB_SERVICE);
        ACTION_USB_PERMISSION = context.getPackageName() + ".USB_PERMISSION";
    }

    private final BroadcastReceiver usbReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context ctx, Intent intent) {
            if (!ACTION_USB_PERMISSION.equals(intent.getAction())) {
                return;
            }
            synchronized (this) {
                UsbDevice usbDevice = intent.getParcelableExtra(UsbManager.EXTRA_DEVICE);
                boolean granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false);

                if (granted && usbDevice != null) {
                    getFd(usbDevice);
                } else {
                    if (callback != null) callback.onDenied(usbDevice);
                }
            }
            context.unregisterReceiver(this);
        }
    };

    public boolean hasAnyUsbDevice() {
        if (usbManager == null) return false;
        return !usbManager.getDeviceList().isEmpty();
    }

    public void requestPermission(UsbDevice device, UsbFdCallback cb) {
        this.callback = cb;

        if (usbManager == null) {
            if (callback != null) callback.onDenied(device);
            return;
        }

        if (usbManager.hasPermission(device)) {
            getFd(device);
            return;
        }

        IntentFilter filter = new IntentFilter(ACTION_USB_PERMISSION);
        ContextCompat.registerReceiver(
                context,
                usbReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED // Android 14+
        );

        Intent intent = new Intent(ACTION_USB_PERMISSION);
        intent.setPackage(context.getPackageName()); // Android 14+

        int flags = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                ? PendingIntent.FLAG_MUTABLE
                : 0;

        PendingIntent permissionIntent = PendingIntent.getBroadcast(
                context, 0, intent, flags);

        usbManager.requestPermission(device, permissionIntent);
    }

    private void getFd(UsbDevice device) {
        connection = usbManager.openDevice(device);
        if (connection == null) {
            if (callback != null) callback.onDenied(device);
            return;
        }
        int fd = connection.getFileDescriptor();
        if (callback != null) callback.onGranted(device, connection, fd);
        // DON'T DO THIS: connection.close();
    }
}
