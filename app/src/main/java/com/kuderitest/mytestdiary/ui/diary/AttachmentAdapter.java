package com.kuderitest.mytestdiary.ui.diary;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.kuderitest.mytestdiary.data.entity.Attachment;
import com.kuderitest.mytestdiary.databinding.ItemAttachmentBinding;

import java.io.File;
import java.util.List;

public class AttachmentAdapter extends RecyclerView.Adapter<AttachmentAdapter.ViewHolder> {

    public interface OnDeleteListener {
        void onDelete(Attachment att);
    }

    private final List<Attachment> list;
    private final OnDeleteListener deleteListener;

    public AttachmentAdapter(List<Attachment> list, OnDeleteListener deleteListener) {
        this.list = list;
        this.deleteListener = deleteListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAttachmentBinding binding = ItemAttachmentBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(list.get(position));
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemAttachmentBinding binding;

        ViewHolder(ItemAttachmentBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Attachment att) {
            Glide.with(binding.getRoot().getContext())
                    .load(new File(att.filePath))
                    .centerCrop()
                    .into(binding.ivThumbnail);

            binding.btnDelete.setOnClickListener(v -> deleteListener.onDelete(att));
        }
    }
}
