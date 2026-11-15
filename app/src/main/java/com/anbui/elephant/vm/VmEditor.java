package com.anbui.elephant.vm;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import hey.bread.vm.AppConfig;
import hey.bread.vm.main.core.PendingCommand;
import hey.bread.vm.main.vms.DataMainRoms;
import hey.bread.vm.manager.database.DatabaseCenter;
import hey.bread.vm.manager.VmFileManager;
import hey.bread.vm.manager.database.IdManager;
import hey.bread.vm.manager.database.VmListManager;
import hey.bread.vm.utils.FileUtils;
import hey.bread.vm.utils.JSONUtils;

public class VmEditor {
    public static boolean handle() {
        if (
                PendingCommand.vmId == null ||
                PendingCommand.vmConfig == null ||
                PendingCommand.paramsNotebookConfig == null
        ) return false;

        return handle(PendingCommand.vmId, PendingCommand.vmConfig, PendingCommand.paramsNotebookConfig, PendingCommand.forceCreate);
    }

    public static boolean handle(String vmId, String vmConfig, String paramsNotebookConfig, boolean forceCreate) {
        if (!FileUtils.exists(AppConfig.romsdatajson))
            if (!FileUtils.writeString(AppConfig.romsdatajson, "[]")) return false;

        if (!JSONUtils.isValidFromFile(AppConfig.romsdatajson))  return false;

        String vmIdReady = vmId.isEmpty() ? IdManager.generateVmId() : vmId;
        DataMainRoms data = new Gson().fromJson(vmConfig, new TypeToken<DataMainRoms>() {
        }.getType());
        data.id = vmIdReady;
        if (!forceCreate && DatabaseCenter.isItemExist(vmIdReady)) {
            if (!DatabaseCenter.edit(data)) return false;
        } else {
            if (!FileUtils.isEmpty(VmFileManager.quickGetPath(vmIdReady ))) vmIdReady  = IdManager.generateVmId();
            if (!VmListManager.isValidId(vmIdReady)) return false;
            if (!DatabaseCenter.add(data)) return false;

            PendingCommand.forceCreate = true;
        }

        return FileUtils.writeString(VmFileManager.getCreateCommandConfigFile(vmIdReady), paramsNotebookConfig);
    }
}
