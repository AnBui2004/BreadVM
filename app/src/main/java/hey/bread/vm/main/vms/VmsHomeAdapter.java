package hey.bread.vm.main.vms;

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

import com.bumptech.glide.Glide;
import com.bumptech.glide.signature.ObjectKey;

import hey.bread.vm.AppConfig;
import hey.bread.vm.R;
import hey.bread.vm.VMManager;
import hey.bread.vm.main.core.Event;
import hey.bread.vm.main.core.MainConfigs;
import hey.bread.vm.main.core.MainStartVM;
import hey.bread.vm.main.core.RomOptionsDialog;
import hey.bread.vm.main.core.SharedData;
import hey.bread.vm.main.core.SharedViewModel;
import hey.bread.vm.manager.VmFileManager;
import hey.bread.vm.manager.database.DatabaseCenter;
import hey.bread.vm.manager.database.VmListManager;
import hey.bread.vm.settings.SettingsData;
import hey.bread.vm.utils.DialogUtils;
import hey.bread.vm.utils.FileUtils;

import java.io.File;
import java.util.Collections;
import java.util.List;

public class VmsHomeAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder>{
    private final Activity activity;
    private final LayoutInflater inflater;
    private final List<DataMainRoms> data;

    public DataMainRoms getItem(int position) {
        if (position < 0 || position >= data.size()) return null;
        return data.get(position);
    }

    ItemTouchHelper itemTouchHelper;
    public void setItemTouchHelper(ItemTouchHelper itemTouchHelper) {
        this.itemTouchHelper = itemTouchHelper;
    }

    public VmsHomeAdapter(Activity activity, List<DataMainRoms> data) {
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
        final DataMainRoms current = data.get(position);

        if (current == null || !VmListManager.isValidId(current.id)) {
            myHolder.ivIcon.setImageResource(R.drawable.ic_computer_180dp_with_padding);
            myHolder.textName.setText(activity.getString(R.string.unknow));
            myHolder.textArch.setText(activity.getString(R.string.unknow));

            myHolder.cdRoms.setOnClickListener(view -> DialogUtils.twoDialog(
                    activity,
                    activity.getString(R.string.oops),
                    activity.getString(R.string.delete_broken_vm_content),
                    activity.getString(R.string.ok),
                    activity.getString(R.string.cancel),
                    true,
                    R.drawable.error_96px,
                    true,
                    () -> {
                        boolean isDeleted;

                        // Prevent accidental deletion if id already exists.
                        if (current != null && current.id != null && !current.id.isEmpty())
                            isDeleted = DatabaseCenter.delete(current.id);
                        else
                            isDeleted = DatabaseCenter.delete(position);

                        if (isDeleted) {
                            SharedViewModel sharedViewModel = new ViewModelProvider((ViewModelStoreOwner) activity).get(SharedViewModel.class);
                            sharedViewModel.requestRefreshVmList.setValue(new Event<>(false));
                        }
                    },
                    null,
                    null
            ));

            return;
        }

        myHolder.textName.setText(current.name);

        if (current.isFolder) {
            myHolder.textArch.setText(R.string.folder);

            myHolder.cdRoms.setOnClickListener(v -> {
                SharedViewModel sharedViewModel = new ViewModelProvider((ViewModelStoreOwner) activity).get(SharedViewModel.class);
                sharedViewModel.loadBranch.setValue(new Event<>(current));
            });
        } else {
            myHolder.textArch.setText(current.arch);

            MainConfigs.refreshVmIds.remove(current.id);

            myHolder.cdRoms.setOnClickListener(view -> MainStartVM.startNow(activity, current));
        }

        if (!current.thumbnail.isEmpty() && FileUtils.isFileExists(current.thumbnail)){
            File file = new File(current.thumbnail);
            Glide.with(myHolder.ivIcon)
                    .load(file)
                    .signature(new ObjectKey(file.lastModified()))
                    .placeholder(current.isFolder ? R.drawable.ic_folder_180dp_with_padding : R.drawable.ic_computer_180dp_with_padding)
                    .error(current.isFolder ? R.drawable.ic_folder_180dp_with_padding : R.drawable.ic_computer_180dp_with_padding)
                    .into(myHolder.ivIcon);
        } else if (!current.isFolder && VmFileManager.isScreenshotPngExists(current.id)) {
            File file = new File(VmFileManager.getScreenshotPng(current.id));
            Glide.with(myHolder.ivIcon)
                    .load(file)
                    .signature(new ObjectKey(file.lastModified()))
                    .placeholder(R.drawable.ic_computer_180dp_with_padding)
                    .error(R.drawable.ic_computer_180dp_with_padding)
                    .into(myHolder.ivIcon);
        } else if (current.isFolder) {
            myHolder.ivIcon.setImageResource(R.drawable.ic_folder_180dp_with_padding);
        } else {
            VMManager.setIconWithName(myHolder.ivIcon, current.name);
        }

        myHolder.pin.setImageResource(current.pin ? R.drawable.keep_24px : R.drawable.fiber_manual_record_24px);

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

    public void updateData(List<DataMainRoms> newData) {
        if (SettingsData.sort(activity) == AppConfig.SORT_BY_NAME) {
            Collections.sort(newData, (o1, o2) -> {
                if (o1.name == null && o2.name == null) return 0;
                if (o1.name == null) return 1;
                if (o2.name == null) return -1;

                return o1.name.compareToIgnoreCase(o2.name);
            });
        }

        Collections.sort(newData, (o1, o2) -> {
            if (o1 == null && o2 == null) return 0;
            if (o1 == null) return 1;
            if (o2 == null) return -1;
            if (o1.pin && !o2.pin) return -1;
            if (!o1.pin && o2.pin) return 1;
            if (o1.isFolder && !o2.isFolder) return -1;
            if (!o1.isFolder && o2.isFolder) return 1;

            return 0;
        });

        DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new VmsDiffUtil(this.data, newData));
        this.data.clear();
        this.data.addAll(newData);
        diffResult.dispatchUpdatesTo(this);

        SharedData.dataVms.clear();
        SharedData.dataVms.addAll(newData);
    }
}
