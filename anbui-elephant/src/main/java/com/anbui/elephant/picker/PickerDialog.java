package com.anbui.elephant.picker;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.anbui.elephant.R;
import com.anbui.elephant.databinding.ElephantPickerDialogBinding;
import com.anbui.elephant.databinding.ElephantPickerDialogItemBinding;
import com.google.android.material.color.MaterialColors;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Objects;

public class PickerDialog {
    public static void show(Activity activity, ArrayList<HashMap<String, Object>> list, int position, PickerDialogCallback callback, String title) {
        show(activity, list, position, callback, title, true);
    }

    public static void show(Activity activity, ArrayList<HashMap<String, Object>> list, int position, PickerDialogCallback callback, String title, boolean markSelected) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        LinearLayoutManager layoutmanager = new LinearLayoutManager(activity);
        ElephantPickerDialogBinding binding = ElephantPickerDialogBinding.inflate(activity.getLayoutInflater());

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setView(binding.getRoot())
                .create();

        binding.tvTitle.setText(title);
        binding.btnClose.setOnClickListener(v -> dialog.dismiss());

        binding.list.setAdapter(new RecyclerviewAdapter(activity, dialog, list, position, callback, markSelected));
        binding.list.setLayoutManager(layoutmanager);

        if (activity.isFinishing() || activity.isDestroyed()) return;
        dialog.show();

        binding.list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                boolean canScrollUp = rv.canScrollVertically(-1);
                boolean canScrollDown = rv.canScrollVertically(1);

                binding.dvTop.setVisibility(canScrollUp ? View.VISIBLE : View.INVISIBLE);
                binding.dvBottom.setVisibility(canScrollDown ? View.VISIBLE : View.INVISIBLE);
            }
        });

        if (position > -1) binding.list.scrollToPosition(position);
    }

    private static class RecyclerviewAdapter extends RecyclerView.Adapter<RecyclerviewAdapter.ViewHolder> {

        Activity activity;
        ArrayList<HashMap<String, Object>> data;
        int currentPosition;
        boolean markSelected;
        AlertDialog dialog;
        PickerDialogCallback callback;

        public RecyclerviewAdapter(Activity activity, AlertDialog alertDialog, ArrayList<HashMap<String, Object>> arr, int position, PickerDialogCallback callback, boolean markSelected) {
            this.activity = activity;
            data = arr;
            currentPosition = position;
            dialog = alertDialog;
            this.callback = callback;
            this.markSelected = markSelected;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater inflater = activity.getLayoutInflater();
            ElephantPickerDialogItemBinding simpleLayoutListViewWithCheckBinding =
                    ElephantPickerDialogItemBinding.inflate(inflater, parent, false);
            return new ViewHolder(simpleLayoutListViewWithCheckBinding.getRoot());
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, final int position) {
            View view = holder.itemView;
            TextView title = view.findViewById(R.id.textview);
            ImageView check = view.findViewById(R.id.iv_check);
            title.setText(Objects.requireNonNull(data.get(position).get("name")).toString());
            title.setTextColor(MaterialColors.getColor(title, markSelected && position == currentPosition ? androidx.appcompat.R.attr.colorPrimary : com.google.android.material.R.attr.colorOnSurface));
            view.setBackgroundResource(markSelected && position == currentPosition ? R.drawable.elephant_dialog_button_shape_single : R.drawable.elephant_dialog_button_shape_click_effect);
            check.setVisibility(markSelected && position == currentPosition ? View.VISIBLE : View.INVISIBLE);
            view.findViewById(R.id.main).setOnClickListener(v -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                callback.onSelected(
                        position,
                        data.get(position).get("name") != null ? Objects.requireNonNull(data.get(position).get("name")).toString() : null,
                        data.get(position).get("value") != null ? Objects.requireNonNull(data.get(position).get("value")) : null
                );
                dialog.dismiss();
            });
        }

        @Override
        public int getItemCount() {
            return data.size();
        }

        public static class ViewHolder extends RecyclerView.ViewHolder {
            public ViewHolder(View v) {
                super(v);
            }
        }
    }
}
