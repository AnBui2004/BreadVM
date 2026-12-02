package hey.bread.vm.main.vms;

import hey.bread.vm.utils.UIUtils;

import com.anbui.elephant.database.DataCoordinationCenter;
import com.anbui.elephant.database.IdManager;
import com.anbui.elephant.database.bread.DataItem;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelStoreOwner;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.anbui.elephant.dialog.AlertDialog;
import com.anbui.elephant.utils.IOFileUtils;
import com.bumptech.glide.Glide;
import com.bumptech.glide.signature.ObjectKey;

import hey.bread.vm.R;
import hey.bread.vm.main.core.Event;
import hey.bread.vm.main.core.MainConfigs;
import hey.bread.vm.main.core.MainStartVM;
import hey.bread.vm.main.core.RomOptionsDialog;
import hey.bread.vm.main.core.SharedData;
import hey.bread.vm.main.core.SharedViewModel;
import hey.bread.vm.manager.VmFileManager;

import com.anbui.elephant.database.DatabaseTree;

import java.io.File;
import java.util.List;

public class VmsHomeAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder>{
    private final Activity activity;
    private final LayoutInflater inflater;
    private final List<DataItem> data;

    public DataItem getItem(int position) {
        if (position < 0 || position >= data.size()) return null;
        return data.get(position);
    }

    ItemTouchHelper itemTouchHelper;
    public void setItemTouchHelper(ItemTouchHelper itemTouchHelper) {
        this.itemTouchHelper = itemTouchHelper;
    }

    public VmsHomeAdapter(Activity activity, List<DataItem> data) {
        this.activity = activity;
        inflater = LayoutInflater.from(activity);
        this.data = data;
    }

    // Inflate the layout when viewholder created
    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = inflater.inflate(R.layout.container_main_roms, parent, false);
        return new MyHolder(view);
    }

    // Bind data
    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, final int _position) {

        int position = holder.getBindingAdapterPosition();
        if (position == RecyclerView.NO_POSITION) return;

        holder.itemView.setAlpha(1);
        holder.itemView.setTranslationX(0);
        holder.itemView.setTranslationY(0);
        holder.itemView.setScaleY(1);
        holder.itemView.setScaleX(1);

        // Get current position of item in recyclerview to bind data and assign values from list
        final MyHolder myHolder = (MyHolder) holder;
        final DataItem current = data.get(position);

        if (current == null || !IdManager.isValid(current.getId())) {
            myHolder.ivIcon.setImageResource(R.drawable.default_vm_thumbnail);
            myHolder.textName.setText(activity.getString(R.string.unknow));
            myHolder.textArch.setText(activity.getString(R.string.unknow));

            myHolder.cdRoms.setOnClickListener(view -> new AlertDialog()
                    .setIcon(R.drawable.error_96px)
                    .setTitle(R.string.oops)
                    .setMessage(R.string.delete_broken_vm_content)
                    .setOnPositiveButtonClicked(R.string.ok, () -> {
                        boolean isDeleted;

                        // Prevent accidental deletion if id already exists.
                        if (current != null && current.getId() != null && !current.getId().isEmpty())
                            isDeleted = DataCoordinationCenter.delete(MainConfigs.currentBranch, current.getId());
                        else
                            isDeleted = DataCoordinationCenter.delete(MainConfigs.currentBranch, position);

                        if (isDeleted) {
                            SharedViewModel sharedViewModel = new ViewModelProvider((ViewModelStoreOwner) activity).get(SharedViewModel.class);
                            sharedViewModel.requestRefreshVmList.setValue(new Event<>(false));
                        }
                    })
                    .setOnNegativeButtonClicked(R.string.cancel)
                    .setError(true)
                    .showDialog(activity));

            return;
        }

        myHolder.textName.setText(current.getName());

        if (current.isFolder()) {
            myHolder.textArch.setText(R.string.folder);

            myHolder.cdRoms.setOnClickListener(v -> {
                SharedViewModel sharedViewModel = new ViewModelProvider((ViewModelStoreOwner) activity).get(SharedViewModel.class);
                sharedViewModel.loadBranch.setValue(new Event<>(current));
            });
        } else {
            myHolder.textArch.setText(current.getArch());
            myHolder.cdRoms.setOnClickListener(view -> MainStartVM.startNow(activity, current));
        }

        if (!current.getThumbnail().isEmpty() && IOFileUtils.exists(current.getThumbnail())){
            File file = new File(current.getThumbnail());
            Glide.with(myHolder.ivIcon)
                    .load(file)
                    .signature(new ObjectKey(file.lastModified()))
                    .placeholder(current.isFolder() ? R.drawable.default_folder_thumbnail : R.drawable.default_vm_thumbnail)
                    .error(current.isFolder() ? R.drawable.default_folder_thumbnail : R.drawable.default_vm_thumbnail)
                    .into(myHolder.ivIcon);
        } else if (!current.isFolder() && VmFileManager.isScreenshotPngExists(current.getId())) {
            File file = new File(VmFileManager.getScreenshotPng(current.getId()));
            Glide.with(myHolder.ivIcon)
                    .load(file)
                    .signature(new ObjectKey(file.lastModified()))
                    .placeholder(R.drawable.default_vm_thumbnail)
                    .error(R.drawable.default_vm_thumbnail)
                    .into(myHolder.ivIcon);
        } else if (current.isFolder()) {
            myHolder.ivIcon.setImageResource(R.drawable.default_folder_thumbnail);
        } else {
            myHolder.ivIcon.setImageResource(UIUtils.getDefaultThumbnail(current.getName()));
        }

        myHolder.pin.setImageResource(current.isPin() ? R.drawable.keep_24px : R.drawable.fiber_manual_record_24px);

        myHolder.cdRoms.setOnLongClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) return true;

            RomOptionsDialog.show(activity, current);
            return true;
        });

        myHolder.pin.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                if (itemTouchHelper != null) {
                    itemTouchHelper.startDrag(holder);
                    return true;
                }
            }
            return false;
        });

        MainConfigs.refreshVmIds.remove(current.getId());
    }

    // return total item from List
    @Override
    public int getItemCount() {
        return data.size();
    }

    static class MyHolder extends RecyclerView.ViewHolder {

        CardView cdRoms;
        TextView textName, textArch;
        ImageView ivIcon;
        ImageView pin;

        // create constructor to get widget reference
        public MyHolder(View itemView) {
            super(itemView);
            cdRoms = itemView.findViewById(R.id.cdItem);
            textName = itemView.findViewById(R.id.textName);
            textArch = itemView.findViewById(R.id.textArch);
            ivIcon = itemView.findViewById(R.id.ivIcon);
            pin = itemView.findViewById(R.id.iv_pin);
        }

    }

    public void updateData(List<DataItem> newData) {
        List<DataItem> sortedList = DatabaseTree.sort(activity, newData);

        DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new VmsDiffUtil(this.data, sortedList));
        this.data.clear();
        this.data.addAll(sortedList);
        diffResult.dispatchUpdatesTo(this);

        SharedData.dataVms.clear();
        SharedData.dataVms.addAll(sortedList);
    }
}
