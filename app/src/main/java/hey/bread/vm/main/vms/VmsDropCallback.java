package hey.bread.vm.main.vms;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelStoreOwner;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import hey.bread.vm.main.core.Event;
import hey.bread.vm.main.core.MainConfigs;
import hey.bread.vm.main.core.SharedViewModel;
import hey.bread.vm.manager.VmTree;

public class VmsDropCallback extends ItemTouchHelper.Callback {

    Context context;
    final VmsHomeAdapter adapter;
    RecyclerView.ViewHolder targetViewHolder = null;

    public VmsDropCallback(Context context, VmsHomeAdapter adapter) {
        this.context = context;
        this.adapter = adapter;
    }

    @Override
    public int getMovementFlags(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder) {
        return makeMovementFlags(ItemTouchHelper.UP | ItemTouchHelper.DOWN | ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT, 0);
    }

    @Override
    public boolean isLongPressDragEnabled() {
        return false;
    }

    @Override
    public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
        targetViewHolder = target;
        return true;
    }

    @Override
    public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {

    }

    @Override
    public void clearView(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder) {
        super.clearView(recyclerView, viewHolder);

        if (targetViewHolder != null) {
            int fromPosition = viewHolder.getAbsoluteAdapterPosition();
            int toPosition = targetViewHolder.getAbsoluteAdapterPosition();

            if (fromPosition != RecyclerView.NO_POSITION && toPosition != RecyclerView.NO_POSITION) {

                DataMainRoms itemFrom = adapter.getItem(fromPosition);
                DataMainRoms itemTo = adapter.getItem(toPosition);
                if (itemTo.isFolder) {
                    float currentCenterX = viewHolder.itemView.getX() + (viewHolder.itemView.getWidth() / 2f);
                    float currentCenterY = viewHolder.itemView.getY() + (viewHolder.itemView.getHeight() / 2f);

                    float targetCenterX = targetViewHolder.itemView.getX() + (targetViewHolder.itemView.getWidth() / 2f);
                    float targetCenterY = targetViewHolder.itemView.getY() + (targetViewHolder.itemView.getHeight() / 2f);

                    float dx = targetCenterX - currentCenterX;
                    float dy = targetCenterY - currentCenterY;

                    viewHolder.itemView.animate().alpha(0).translationX(dx).translationY(dy).alpha(0f).setDuration(200).withEndAction(() -> {
                        if (!VmTree.move(MainConfigs.currentBranch, itemFrom, itemTo.vmID)) {
                            viewHolder.itemView.animate().alpha(1).translationX(0).translationY(0).setDuration(200).start();
                        }

                        MainConfigs.refreshVmIds.add(itemFrom.vmID);
                        SharedViewModel sharedViewModel = new ViewModelProvider((ViewModelStoreOwner) context).get(SharedViewModel.class);
                        sharedViewModel.requestRefreshVmList.setValue(new Event<>(false));
                    }).start();
                }
            }

            targetViewHolder = null;
        }
    }
}
