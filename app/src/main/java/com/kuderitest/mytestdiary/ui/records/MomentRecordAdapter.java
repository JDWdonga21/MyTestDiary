package com.kuderitest.mytestdiary.ui.records;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.kuderitest.mytestdiary.data.entity.MomentNote;
import com.kuderitest.mytestdiary.databinding.ItemMomentNoteFullBinding;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MomentRecordAdapter extends RecyclerView.Adapter<MomentRecordAdapter.ViewHolder> {

    public interface OnActionListener {
        void onEdit(MomentNote note);
        void onDelete(MomentNote note);
    }

    private List<MomentNote> list;
    private OnActionListener actionListener;
    private final SimpleDateFormat dtFmt =
        new SimpleDateFormat("yyyy-MM-dd  HH:mm", Locale.getDefault());

    public MomentRecordAdapter(List<MomentNote> list) {
        this.list = list;
    }

    public void setActionListener(OnActionListener listener) {
        this.actionListener = listener;
    }

    public void setList(List<MomentNote> list) {
        this.list = list;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemMomentNoteFullBinding binding = ItemMomentNoteFullBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MomentNote note = list.get(position);
        holder.binding.tvDatetime.setText(dtFmt.format(new Date(note.recordedAt)));
        holder.binding.tvContent.setText(note.content);

        holder.binding.btnEdit.setOnClickListener(v -> {
            if (actionListener != null) actionListener.onEdit(note);
        });
        holder.binding.btnDelete.setOnClickListener(v -> {
            if (actionListener != null) actionListener.onDelete(note);
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemMomentNoteFullBinding binding;
        ViewHolder(ItemMomentNoteFullBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
