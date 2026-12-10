package com.anbui.elephant.database;

import java.util.UUID;

public class IdManager {
    public static String generate() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    public static boolean isValid(String vmId) {
        if (vmId == null || vmId.isEmpty())
            return false;

        return vmId.matches("^[a-zA-Z0-9_]+$");
    }
}
