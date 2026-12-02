package hey.bread.vm.main.vms;

import com.anbui.elephant.database.bread.DataItem;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelStoreOwner;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import hey.bread.vm.main.core.Event;
import hey.bread.vm.main.core.MainConfigs;
import hey.bread.vm.main.core.SharedViewModel;
import com.anbui.elephant.database.DatabaseTree;

public class VmsDropCallback extends ItemTouchHelper.Callback {

    Context context;
    final VmsHomeAdapter adapter;
    RecyclerView.ViewHolder targetViewHolder = null;
    boolean isOverflowTopEdge = false;

    public VmsDropCallback(Context context, VmsHomeAdapter adapter) {
        this.context = context;
        this.adapter = adapter;
    }

    @Override
    public void onChildDraw(@NonNull Canvas c, @NonNull RecyclerView recyclerView,
                            @NonNull RecyclerView.ViewHolder viewHolder,
                            float dX, float dY, int actionState, boolean isCurrentlyActive) {
        super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive);

        if (isCurrentlyActive) {
            float currentTop = viewHolder.itemView.getTop() + dY;
            int viewHeight = viewHolder.itemView.getHeight();
            float centerX = currentTop + (viewHeight / 2f);
            float centerY = currentTop + (viewHeight / 2f);
            isOverflowTopEdge = centerY < 0;

            View underView = recyclerView.findChildViewUnder(centerX, centerY);

            if ((Math.abs(dX) < viewHolder.itemView.getWidth() / 4f && Math.abs(dY) < viewHolder.itemView.getHeight() / 4f) || underView == null) {
                targetViewHolder = null;
                viewHolder.itemView.animate().scaleX(1).scaleY(1).setDuration(200).start();
            }
        }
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
        DataItem item = adapter.getItem(target.getAbsoluteAdapterPosition());
        viewHolder.itemView.animate().scaleX(item.isFolder() ? 0.9f : 1).scaleY(item.isFolder() ? 0.9f : 1).setDuration(200).start();
        return true;
    }

    @Override
    public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {

    }

    @Override
    public void clearView(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder) {
        super.clearView(recyclerView, viewHolder);

        viewHolder.itemView.animate().scaleX(1).scaleY(1).setDuration(200).start();

        int fromPosition = viewHolder.getAbsoluteAdapterPosition();
        DataItem itemFrom = adapter.getItem(fromPosition);

        if (isOverflowTopEdge) {
            if (!MainConfigs.currentBranch.equals(DatabaseTree.MAIN_BRANCH) && MainConfigs.historyBranchLevel.size() > 1) {
                viewHolder.itemView.animate().alpha(0).translationY(recyclerView.getHeight() * -1).scaleX(0).scaleY(0).alpha(0).setDuration(200).withEndAction(() -> {
                    if (!DatabaseTree.move(MainConfigs.currentBranch, adapter.getItem(viewHolder.getAbsoluteAdapterPosition()), MainConfigs.historyBranchLevel.get(MainConfigs.historyBranchLevel.size() - 2).getId())) {
                        viewHolder.itemView.animate().translationX(0).translationY(0).scaleX(1).scaleY(1).alpha(1).setDuration(200).start();
                    }
                    requestRefreshVmList(itemFrom.getId());
                }).start();
            }

            isOverflowTopEdge = false;
        } else if (targetViewHolder != null) {
            int toPosition = targetViewHolder.getAbsoluteAdapterPosition();

            if (fromPosition != RecyclerView.NO_POSITION && toPosition != RecyclerView.NO_POSITION) {
                DataItem itemTo = adapter.getItem(toPosition);
                if (itemTo.isFolder()) {
                    float currentCenterX = viewHolder.itemView.getX() + (viewHolder.itemView.getWidth() / 2f);
                    float currentCenterY = viewHolder.itemView.getY() + (viewHolder.itemView.getHeight() / 2f);

                    float targetCenterX = targetViewHolder.itemView.getX() + (targetViewHolder.itemView.getWidth() / 2f);
                    float targetCenterY = targetViewHolder.itemView.getY() + (targetViewHolder.itemView.getHeight() / 2f);

                    float dx = targetCenterX - currentCenterX;
                    float dy = targetCenterY - currentCenterY;

                    viewHolder.itemView.animate().alpha(0).translationX(dx).translationY(dy).scaleX(0).scaleY(0).alpha(0).setDuration(200).withEndAction(() -> {
                        if (!DatabaseTree.move(MainConfigs.currentBranch, itemFrom, itemTo.getId())) {
                            viewHolder.itemView.animate().translationX(0).translationY(0).scaleX(1).scaleY(1).alpha(1).setDuration(200).start();
                        }

                        requestRefreshVmList(itemFrom.getId());
                    }).start();
                }
            }

            targetViewHolder = null;
        }
    }

    void requestRefreshVmList(String vmId) {
        if (vmId != null) MainConfigs.refreshVmIds.add(vmId);
        SharedViewModel sharedViewModel = new ViewModelProvider((ViewModelStoreOwner) context).get(SharedViewModel.class);
        sharedViewModel.requestRefreshVmList.setValue(new Event<>(false));
    }
}
