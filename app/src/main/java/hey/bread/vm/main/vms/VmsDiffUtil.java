package hey.bread.vm.main.vms;

import com.anbui.elephant.database.bread.DataItem;
import com.anbui.elephant.database.bread.DataItemUtils;

import androidx.recyclerview.widget.DiffUtil;

import hey.bread.vm.main.core.MainConfigs;
import hey.bread.vm.manager.database.VmListManager;

import java.util.List;

public class VmsDiffUtil extends DiffUtil.Callback {
    private final List<DataItem> oldList;
    private final List<DataItem> newList;

    public VmsDiffUtil(List<DataItem> oldList, List<DataItem> newList) {
        this.oldList = oldList;
        this.newList = newList;
    }

    @Override
    public int getOldListSize() {
        return oldList.size();
    }

    @Override
    public int getNewListSize() {
        return newList.size();
    }

    @Override
    public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
        return oldList.get(oldItemPosition) != null && newList.get(newItemPosition) != null && oldList.get(oldItemPosition).getId().equals(newList.get(newItemPosition).getId());
    }

    @Override
    public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
        DataItem oldItem = oldList.get(oldItemPosition);
        DataItem newItem = newList.get(newItemPosition);
        if (oldItem == null || newItem == null) return false;
        return !MainConfigs.refreshVmIds.contains(newItem.getId()) && DataItemUtils.isSameOnUi(oldItem, newItem);
    }
}

