package hey.bread.vm.manager.memory;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class RunManager {
    static ConcurrentMap<String, String> vmCommand = new ConcurrentHashMap<>();

    public static void addCommand(String vmId, String command) {
        vmCommand.put(vmId, command);
    }

    public static String getCommand(String vmId) {
        return vmCommand.get(vmId) == null ? "" : vmCommand.get(vmId);
    }

    public static void removeCommand(String vmId) {
        vmCommand.remove(vmId);
    }

    public static void clear() {
        vmCommand.clear();
    }
}
