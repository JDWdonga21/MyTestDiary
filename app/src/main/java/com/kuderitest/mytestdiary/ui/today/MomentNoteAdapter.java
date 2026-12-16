package com.kuderitest.mytestdiary.ui.today;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.kuderitest.mytestdiary.data.entity.MomentNote;
import com.kuderitest.mytestdiary.databinding.ItemMomentNoteBinding;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MomentNoteAdapter extends RecyclerView.Adapter<MomentNoteAdapter.ViewHolder> {

    public interface OnDeleteListener {
        void onDelete(MomentNote note);
    }

    public interface OnEditListener {
        void onEdit(MomentNote note);
    }

    private final List<MomentNote> list;
    private final OnDeleteListener deleteListener;
    private OnEditListener editListener;
    private final SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private final boolean showDelete;

    public MomentNoteAdapter(List<MomentNote> list, OnDeleteListener deleteListener) {
        this(list, deleteListener, true);
    }

    public MomentNoteAdapter(List<MomentNote> list, OnDeleteListener deleteListener, boolean showDelete) {
        this.list = list;
        this.deleteListener = deleteListener;
        this.showDelete = showDelete;
    }

    public void setEditListener(OnEditListener listener) {
        this.editListener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemMomentNoteBinding binding = ItemMomentNoteBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MomentNote note = list.get(position);
        holder.binding.tvTime.setText(timeFmt.format(new Date(note.recordedAt)));
        holder.binding.tvContent.setText(note.content);

        boolean showActions = showDelete;
        holder.binding.btnEdit.setVisibility(showActions ? View.VISIBLE : View.GONE);
        holder.binding.btnDelete.setVisibility(showActions ? View.VISIBLE : View.GONE);

        if (showActions) {
            holder.binding.btnEdit.setOnClickListener(v -> {
                if (editListener != null) editListener.onEdit(note);
            });
            holder.binding.btnDelete.setOnClickListener(v -> deleteListener.onDelete(note));
        }
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemMomentNoteBinding binding;
        ViewHolder(ItemMomentNoteBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
