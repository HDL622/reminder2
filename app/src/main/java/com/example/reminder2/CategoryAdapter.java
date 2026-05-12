package com.example.reminder2;

import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.ViewHolder> {

    private List<Category> categoryList = new ArrayList<>();
    private OnCategoryClickListener clickListener;
    private OnCategoryLongClickListener longClickListener;
    private String selectedCategoryId = "";

    public interface OnCategoryClickListener {
        void onCategoryClick(Category category);
    }

    public interface OnCategoryLongClickListener {
        void onCategoryLongClick(Category category);
    }

    public CategoryAdapter(OnCategoryClickListener clickListener, OnCategoryLongClickListener longClickListener) {
        this.clickListener = clickListener;
        this.longClickListener = longClickListener;
    }

    public void setCategoryList(List<Category> list) {
        this.categoryList = list;
        notifyDataSetChanged();
    }

    public void setSelectedCategoryId(String id) {
        this.selectedCategoryId = id != null ? id : "";
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_category, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Category category = categoryList.get(position);
        holder.textName.setText(category.getName());

        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(category.getColor());
        dot.setSize(24, 24);
        holder.viewDot.setBackground(dot);

        boolean isSelected = category.getId().equals(selectedCategoryId);
        if (isSelected) {
            holder.textName.setTextColor(0xFFFFFFFF);
            holder.itemView.setBackgroundResource(R.drawable.morandi_button_selected_bg);
        } else {
            holder.textName.setTextColor(0xFF4A4340);
            holder.itemView.setBackgroundResource(R.drawable.morandi_button_unselected_bg);
        }

        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) clickListener.onCategoryClick(category);
        });

        holder.itemView.setOnLongClickListener(v -> {
            if (longClickListener != null) {
                longClickListener.onCategoryLongClick(category);
                return true;
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return categoryList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView textName;
        View viewDot;

        ViewHolder(View itemView) {
            super(itemView);
            textName = itemView.findViewById(R.id.textCategoryName);
            viewDot = itemView.findViewById(R.id.viewCategoryDot);
        }
    }
}
