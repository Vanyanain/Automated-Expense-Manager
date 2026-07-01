package com.smartwallet.ui.groups;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.smartwallet.R;
import com.smartwallet.data.local.entity.SplitGroupEntity;

import java.util.ArrayList;
import java.util.List;

public class GroupAdapter extends RecyclerView.Adapter<GroupAdapter.VH> {

    public interface OnClick { void onClick(SplitGroupEntity g); }

    private final List<SplitGroupEntity> items = new ArrayList<>();
    private final OnClick onClick;

    public GroupAdapter(OnClick onClick) { this.onClick = onClick; }

    public void submit(List<SplitGroupEntity> data) {
        items.clear();
        if (data != null) items.addAll(data);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_group, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        SplitGroupEntity g = items.get(position);
        h.name.setText(g.name);
        // Render the members JSON array as a friendly comma list.
        String members = g.membersJson == null ? "" :
                g.membersJson.replaceAll("[\\[\\]\"]", "").replace(",", ", ");
        h.members.setText(members);
        h.itemView.setOnClickListener(v -> onClick.onClick(g));
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final TextView name, members;
        VH(@NonNull View v) {
            super(v);
            name = v.findViewById(R.id.text_name);
            members = v.findViewById(R.id.text_members);
        }
    }
}
