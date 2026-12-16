package com.kuderitest.mytestdiary.ui.records;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.kuderitest.mytestdiary.R;
import com.kuderitest.mytestdiary.data.entity.JournalEntry;
import com.kuderitest.mytestdiary.databinding.ItemJournalBinding;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class JournalAdapter extends RecyclerView.Adapter<JournalAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onClick(JournalEntry entry);
    }

    public interface OnSelectionChangedListener {
        void onSelectionChanged(int count);
    }

    private List<JournalEntry> list = new ArrayList<>();
    private final OnItemClickListener clickListener;
    private OnSelectionChangedListener selectionListener;
    private boolean selectionMode = false;
    private final Set<Integer> selectedIds = new HashSet<>();

    public JournalAdapter(OnItemClickListener clickListener) {
        this.clickListener = clickListener;
    }

    public void setSelectionListener(OnSelectionChangedListener listener) {
        this.selectionListener = listener;
    }

    public void submitList(List<JournalEntry> newList) {
        list = newList != null ? newList : new ArrayList<>();
        selectedIds.clear();
        notifyDataSetChanged();
    }

    public void enterSelectionMode() {
        selectionMode = true;
        selectedIds.clear();
        notifyDataSetChanged();
    }

    public void exitSelectionMode() {
        selectionMode = false;
        selectedIds.clear();
        notifyDataSetChanged();
    }

    public List<Integer> getSelectedIds() {
        return new ArrayList<>(selectedIds);
    }

    public int getSelectedCount() {
        return selectedIds.size();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemJournalBinding binding = ItemJournalBinding.inflate(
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
        private final ItemJournalBinding binding;

        ViewHolder(ItemJournalBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(JournalEntry entry) {
            String title = (entry.title != null && !entry.title.isEmpty()) ? entry.title : "(제목 없음)";
            binding.tvTitle.setText(title);
            binding.tvContentPreview.setText(entry.content != null ? entry.content : "");
            binding.tvDate.setText(entry.recordDate);
            binding.ivFavorite.setVisibility(entry.isFavorite == 1 ? View.VISIBLE : View.GONE);

            int weatherRes = getWeatherRes(entry.weatherType);
            if (weatherRes != 0) binding.ivWeather.setImageResource(weatherRes);
            else binding.ivWeather.setImageDrawable(null);

            // 선택 모드
            if (selectionMode) {
                binding.cbSelect.setVisibility(View.VISIBLE);
                binding.cbSelect.setChecked(selectedIds.contains(entry.id));
                binding.getRoot().setOnClickListener(v -> {
                    if (selectedIds.contains(entry.id)) selectedIds.remove(entry.id);
                    else selectedIds.add(entry.id);
                    binding.cbSelect.setChecked(selectedIds.contains(entry.id));
                    if (selectionListener != null) selectionListener.onSelectionChanged(selectedIds.size());
                });
            } else {
                binding.cbSelect.setVisibility(View.GONE);
                binding.getRoot().setOnClickListener(v -> clickListener.onClick(entry));
            }
        }

        private int getWeatherRes(int type) {
            switch (type) {
                case 0: return R.drawable.img_sun;
                case 1: return R.drawable.img_cloudy;
                case 2: return R.drawable.img_cloud;
                case 3: return R.drawable.img_bad_cloud;
                case 4: return R.drawable.img_rainy;
                case 5: return R.drawable.img_snowy;
                default: return 0;
            }
        }
    }
}
