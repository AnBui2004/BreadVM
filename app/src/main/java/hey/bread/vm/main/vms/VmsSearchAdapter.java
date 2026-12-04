package hey.bread.vm.main.vms;

import com.anbui.elephant.database.IdManager;
import com.anbui.elephant.database.bread.DataItem;

import android.annotation.SuppressLint;
import android.app.Activity;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelStoreOwner;
import androidx.recyclerview.widget.RecyclerView;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.anbui.elephant.utils.IOFileUtils;
import com.bumptech.glide.Glide;
import com.bumptech.glide.signature.ObjectKey;
import hey.bread.vm.R;
import hey.bread.vm.main.MainActivity;
import hey.bread.vm.main.core.Event;
import hey.bread.vm.main.core.RomOptionsDialog;
import hey.bread.vm.main.core.SharedViewModel;
import hey.bread.vm.manager.VmFileManager;
import hey.bread.vm.utils.UIUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class VmsSearchAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private final Activity activity;
    private final LayoutInflater inflater;
    private List<DataItem> fullList;
    private final List<DataItem> displayList;
    private final boolean isBrighterItemBackground;

    public VmsSearchAdapter(Activity activity, List<DataItem> data, boolean isBrighterItemBackground) {
        this.activity = activity;
        inflater = LayoutInflater.from(activity);
        fullList = data;
        this.isBrighterItemBackground = isBrighterItemBackground;
        displayList = new ArrayList<>();
        loadMore();
    }

    // Inflate the layout when viewholder created
    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = inflater.inflate(R.layout.container_roms, parent, false);
        return new MyHolder(view);
    }

    // Bind data
    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, final int position) {

        // Get current position of item in recyclerview to bind data and assign values from list
        final MyHolder myHolder = (MyHolder) holder;
        final DataItem current = displayList.get(position);

        UIUtils.setBackgroundItemInList(myHolder.linearItem, position, displayList.size(), isBrighterItemBackground);

        if (current == null || !IdManager.isValid(current.getId())) {
            myHolder.ivIcon.setImageResource(R.drawable.default_vm_thumbnail);
            myHolder.textName.setText(activity.getString(R.string.unknow));
            myHolder.textSize.setText(activity.getString(R.string.unknow));
            myHolder.linearItem.setAlpha(0.5f);

            myHolder.linearItem.setEnabled(false);
            return;
        } else {
            myHolder.linearItem.setEnabled(true);
            myHolder.linearItem.setAlpha(1f);
        }

        myHolder.textName.setText(current.getName());

        if (current.isFolder()) {
            myHolder.ivIcon.setImageResource(R.drawable.default_folder_thumbnail);
            myHolder.textSize.setText(R.string.folder);

            myHolder.linearItem.setOnClickListener(v -> {
                if (activity instanceof MainActivity mainActivity)
                    mainActivity.binding.searchview.hide();

                SharedViewModel sharedViewModel = new ViewModelProvider((ViewModelStoreOwner) activity).get(SharedViewModel.class);
                sharedViewModel.loadBranch.setValue(new Event<>(current));
            });

            myHolder.linearItem.setOnLongClickListener(v -> {
                RomOptionsDialog.show(activity, current);
                return true;
            });
        } else {
            myHolder.textSize.setText(current.getArch());
            myHolder.linearItem.setOnClickListener(view -> RomOptionsDialog.show(activity, current));
            myHolder.linearItem.setOnLongClickListener(null);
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

        myHolder.textAvail.setVisibility(View.GONE);
    }

    // return total item from List
    @Override
    public int getItemCount() {
        return displayList == null ? 0 : displayList.size();
    }

    static class MyHolder extends RecyclerView.ViewHolder {

        TextView textName, textAvail, textSize;
        ImageView ivIcon;
        LinearLayout linearItem;

        // create constructor to get widget reference
        public MyHolder(View itemView) {
            super(itemView);
            textName = itemView.findViewById(R.id.textName);
            ivIcon = itemView.findViewById(R.id.ivIcon);
            textSize = itemView.findViewById(R.id.textSize);
            textAvail = itemView.findViewById(R.id.textAvail);

            linearItem = itemView.findViewById(R.id.linearItem);
        }

    }

    public void loadMore() {
        int currentSize = displayList.size();
        int nextLimit = Math.min(currentSize + 10, fullList.size());

        if (currentSize >= nextLimit) return;

        displayList.addAll(fullList.subList(currentSize, nextLimit));
        if (currentSize == 0) {
            notifyDataSetChanged();
        } else {
            notifyItemChanged(currentSize - 1);
            notifyItemRangeInserted(currentSize, nextLimit - currentSize);
        }
    }

    public void submitList(List<DataItem> newData) {
        // fullList usually aliases the caller's list (it is assigned in the
        // constructor), so clear() would wipe the data this copy is meant to
        // keep. Replace the reference instead of mutating the source list.
        if (fullList != newData) {
            fullList = new ArrayList<>(newData);
        }

        displayList.clear();

        loadMore();
    }
}
