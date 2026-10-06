package hey.bread.vm.manager;

import android.app.Activity;
import android.app.Dialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import hey.bread.vm.R;
import hey.bread.vm.databinding.DialogFilePickerBinding;
import hey.bread.vm.databinding.ListFileBinding;
import hey.bread.vm.file.FilePickerSettings;
import hey.bread.vm.main.vms.DataMainRoms;

public class TreeBrowserDialog extends DialogFragment {
    DialogFilePickerBinding binding;
    LinearLayoutManager layoutmanager;
    RecyclerviewAdapter adapter;
    TreeBrowserDialogCallback callback;
    FilePickerSettings settings;

    String currentFolder;
    String homeFolder;
    String blockFolder;
    int pickType = -1;

    boolean isShowHiddenFile;
    boolean isShowHiddenDiviers;

    boolean fixTextColor;

    int textColor;

    private final List<HistoryItem> history = new ArrayList<>();
    
    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        binding = DialogFilePickerBinding.inflate(getLayoutInflater());

        settings = new FilePickerSettings(requireActivity());

        isShowHiddenFile = settings.showHiddenFiles();
        isShowHiddenDiviers = settings.divider();

        if (fixTextColor) {
            textColor = binding.tvTitle.getCurrentTextColor();
            binding.tvFullPath.setTextColor(textColor);
            binding.tvNothingHere.setTextColor(textColor);
        }

        AlertDialog dialog = new AlertDialog.Builder(requireActivity()).create();
        dialog.setView(binding.getRoot());

        layoutmanager = new LinearLayoutManager(requireActivity());
        adapter = new RecyclerviewAdapter(requireActivity(), dialog, new ArrayList<>(), callback);
        binding.list.setAdapter(adapter);
        binding.list.setLayoutManager(layoutmanager);

        binding.list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                boolean canScrollUp = rv.canScrollVertically(-1);
                boolean canScrollDown = rv.canScrollVertically(1);

                binding.dvTop.setVisibility(canScrollUp ? View.VISIBLE : View.INVISIBLE);
                binding.dvBottom.setVisibility(canScrollDown ? View.VISIBLE : View.INVISIBLE);
            }
        });

        adapter.load((homeFolder != null && !homeFolder.trim().isEmpty() ? VmTree.MAIN_BRANCH : homeFolder));

        binding.btnHome.setVisibility(View.VISIBLE);
        binding.tvFullPath.setVisibility(View.GONE);
        binding.btnHome.setOnClickListener(v -> {
            history.clear();
            adapter.load(VmTree.MAIN_BRANCH);
        });
        binding.btnUp.setOnClickListener(v -> {
            upFolder();
        });

        binding.btnOpenInOtherApp.setVisibility(View.GONE);

        if (pickType == TYPE_FOLDER) {
            binding.btnPick.setVisibility(View.VISIBLE);

            binding.btnPick.setOnClickListener(v -> {
                if (!isAdded()) return;

                if (callback != null) callback.onPicked(currentFolder);
                dismiss();
            });
        }

        binding.btnClose.setOnClickListener(v -> dismiss());
        
        return dialog;
    }

    public void setHomeFolder(String path) {
        homeFolder = new File(path).getAbsolutePath();
    }

    public void browse(Activity activity) {
        pickType = BROWSE_MODE;
        show(((FragmentActivity) activity).getSupportFragmentManager(), "file_picker");
    }

    public void browse(Activity activity, String path) {
        setHomeFolder(path);
        browse(activity);
    }

    public void pick(Activity activity, int type, TreeBrowserDialogCallback callback) {
        this.callback = callback;
        pickType = type;

        show(((FragmentActivity) activity).getSupportFragmentManager(), "file_picker");
    }

    public void setBlockFolder(String folder) {
        blockFolder = folder == null || folder.isEmpty() ? VmTree.MAIN_BRANCH : folder;
    }

    boolean isLoading;

    private List<DataMainRoms> loadFileList(String folder, String name) {
        currentFolder = folder;

        new Handler(Looper.getMainLooper()).post(() -> binding.btnUp.setVisibility(history.size() > 1 ? View.VISIBLE : View.GONE));

        String folderName = name == null ? (getString(folder == null || folder.isEmpty() || folder.equals(VmTree.MAIN_BRANCH) ? R.string.home : R.string.unknow)) : name;
        if (!isBacking) {
            HistoryItem historyItem = new HistoryItem();
            historyItem.path = folder;
            historyItem.name = folderName;
            history.add(historyItem);
        } else {
            isBacking = false;
        }

        new Handler(Looper.getMainLooper()).post(() -> {
            binding.tvTitle.setText(folderName);
            binding.btnPick.setEnabled(!blockFolder.equals(folder == null || folder.isEmpty() ? VmTree.MAIN_BRANCH : folder));
        });

        List<DataMainRoms> list = VmListManager.getAllVm(VmTree.getBranchPath(folder));

        if (list == null || list.isEmpty()) return new ArrayList<>();

        if (pickType == TYPE_FOLDER) {
            for (int i = 0; i < list.size(); i++) {
                if (!list.get(i).isFolder) {
                    list.get(i).isEnabled = false;
                }
            }
        }

        Collections.sort(list, (o1, o2) -> {
            if (o1.isFolder && !o2.isFolder) return -1;
            if (!o1.isFolder && o2.isFolder) return 1;

            if (o1.itemName == null || o2.itemName == null) {
                return 0;
            }

            return o1.itemName.compareToIgnoreCase(o2.itemName);
        });

        return list;
    }

    public static final int BROWSE_MODE = -1;
    public static final int TYPE_FILE = 0;
    public static final int TYPE_FOLDER = 1;
    
    public interface TreeBrowserDialogCallback {
        void onPicked(String Id);
    }

    private class RecyclerviewAdapter extends RecyclerView.Adapter<RecyclerviewAdapter.ViewHolder> {

        Activity activity;
        List<DataMainRoms> data;
        AlertDialog dialog;
        TreeBrowserDialogCallback callback;

        public RecyclerviewAdapter(Activity activity, AlertDialog alertDialog, List<DataMainRoms> arr, TreeBrowserDialogCallback callback) {
            this.activity = activity;
            data = arr;
            dialog = alertDialog;
            this.callback = callback;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater inflater = activity.getLayoutInflater();
            ListFileBinding binding1 = ListFileBinding.inflate(inflater, parent, false);
            return new ViewHolder(binding1.getRoot());
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, final int position) {
            View view = holder.itemView;
            TextView text = view.findViewById(R.id.text);
            ImageView icon = view.findViewById(R.id.icon);
            text.setText(data.get(position).itemName);
            icon.setImageResource(data.get(position).isFolder ? R.drawable.folder_24px : R.drawable.bread_vm_24px);

            if (fixTextColor) text.setTextColor(textColor);

            LinearLayout main = view.findViewById(R.id.main);

            if (data.get(position).isEnabled) {
                main.setEnabled(true);
                main.setAlpha(1f);
                main.setOnClickListener(v -> {
                    if (data.get(position).isFolder) {
                        load(data.get(position));
                    } else {
                        if (activity.isFinishing() || activity.isDestroyed()) return;
                        if (pickType == BROWSE_MODE) {

                        } else {
                            if (callback != null) callback.onPicked(data.get(position).vmID);
                            dialog.dismiss();
                        }
                    }
                });
            } else {
                main.setAlpha(0.5f);
                main.setOnClickListener(null);
                main.setEnabled(false);
            }

            if (!isShowHiddenDiviers || position == data.size() - 1) {
                view.findViewById(R.id.md_inset_bottom).setVisibility(View.GONE);
            } else {
                view.findViewById(R.id.md_inset_bottom).setVisibility(View.VISIBLE);
            }
        }

        @Override
        public int getItemCount() {
            return data.size();
        }

        public void load(String folderId) {
            DataMainRoms config = new DataMainRoms();
            config.itemName = null;
            config.vmID = folderId;
            load(config);
        }

        public void load(DataMainRoms config) {
            isLoading = true;

            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                if (isAdded() && isLoading) binding.lnLoading.setVisibility(View.VISIBLE);
            }, 200);

            new Thread(() -> {
                List<DataMainRoms> data1 = loadFileList(config.vmID, config.itemName);
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (!isAdded()) return;

                    if (data1.isEmpty()) {
                        binding.lnEmpty.setVisibility(View.VISIBLE);
                        binding.lnBrowse.setVisibility(View.INVISIBLE);
                    } else {
                        binding.lnEmpty.setVisibility(View.INVISIBLE);
                        binding.lnBrowse.setVisibility(View.VISIBLE);
                        data.clear();
                        data.addAll(data1);
                        notifyDataSetChanged();
                    }

                    binding.lnLoading.setVisibility(View.GONE);
                    isLoading = false;
                });
            }).start();
        }

        public static class ViewHolder extends RecyclerView.ViewHolder {
            public ViewHolder(View v) {
                super(v);
            }
        }
    }

    boolean isBacking;

    public boolean upFolder() {
        isBacking = true;

        if (history.size() > 1) {
            history.remove(history.size() - 1);

            DataMainRoms config = new DataMainRoms();
            config.itemName = history.get(history.size() - 1).name;
            config.vmID = history.get(history.size() - 1).path;
            adapter.load(config);
            return true;
        } else {
            return false;
        }
    }

    class HistoryItem {
        String path;
        String name;
    }
}
