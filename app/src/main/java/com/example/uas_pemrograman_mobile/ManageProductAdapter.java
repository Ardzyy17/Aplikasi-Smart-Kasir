package com.example.uas_pemrograman_mobile;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;
import java.util.Locale;

public class ManageProductAdapter extends RecyclerView.Adapter<ManageProductAdapter.ViewHolder> {

    private Context context;
    private List<Product> productList;
    private OnProductActionListener listener;

    public interface OnProductActionListener {
        void onEdit(Product product);
        void onDelete(Product product);
    }

    public ManageProductAdapter(Context context, List<Product> productList, OnProductActionListener listener) {
        this.context = context;
        this.productList = productList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_manage_product, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Product product = productList.get(position);
        holder.tvName.setText(product.getName());
        holder.tvPrice.setText("Rp " + String.format(Locale.US, "%,.0f", product.getPrice()).replace(',', '.'));
        holder.tvStock.setText("stok " + product.getStock());

        if (product.getStock() <= product.getMinStock()) {
            holder.tvTipisBadge.setVisibility(View.VISIBLE);
        } else {
            holder.tvTipisBadge.setVisibility(View.GONE);
        }

        // Set icon based on category (optional, using default for now)
        if ("Minuman".equalsIgnoreCase(product.getCategory())) {
            holder.ivIcon.setImageResource(R.drawable.ic_coffee);
        } else {
            holder.ivIcon.setImageResource(R.drawable.ic_coffee); // Replace with ic_food if available
        }

        holder.btnEdit.setOnClickListener(v -> listener.onEdit(product));
        holder.btnDelete.setOnClickListener(v -> listener.onDelete(product));
    }

    @Override
    public int getItemCount() {
        return productList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvPrice, tvStock, tvTipisBadge;
        ImageView ivIcon, btnEdit, btnDelete;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvManageProdName);
            tvPrice = itemView.findViewById(R.id.tvManageProdPrice);
            tvStock = itemView.findViewById(R.id.tvManageProdStock);
            tvTipisBadge = itemView.findViewById(R.id.tvManageTipisBadge);
            ivIcon = itemView.findViewById(R.id.ivManageProdIcon);
            btnEdit = itemView.findViewById(R.id.btnManageEdit);
            btnDelete = itemView.findViewById(R.id.btnManageDelete);
        }
    }
}
