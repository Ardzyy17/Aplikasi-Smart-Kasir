package com.example.uas_pemrograman_mobile;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ProductViewHolder> {

    private Context context;
    private List<Product> productList;
    private OnItemClickListener listener;
    private OnItemLongClickListener longListener;

    public interface OnItemClickListener {
        void onItemClick(Product product);
    }

    public interface OnItemLongClickListener {
        void onItemLongClick(Product product);
    }

    public ProductAdapter(Context context, List<Product> productList, OnItemClickListener listener, OnItemLongClickListener longListener) {
        this.context = context;
        this.productList = productList;
        this.listener = listener;
        this.longListener = longListener;
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_product, parent, false);
        return new ProductViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
        Product product = productList.get(position);
        holder.tvProdName.setText(product.getName());
        holder.tvProdPrice.setText("Rp " + String.format("%.0f", product.getPrice()));

        if (product.getStock() <= product.getMinStock()) {
            holder.tvProdStock.setText("Stok Menipis: " + product.getStock());
            holder.tvProdStock.setTextColor(Color.RED);
        } else {
            holder.tvProdStock.setText("Stok: " + product.getStock());
            holder.tvProdStock.setTextColor(Color.GRAY);
        }

        // Tampilkan badge jumlah jika terpilih
        if (product.getSelectedCount() > 0) {
            holder.tvSelectedCount.setVisibility(View.VISIBLE);
            holder.tvSelectedCount.setText(String.valueOf(product.getSelectedCount()));
        } else {
            holder.tvSelectedCount.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> listener.onItemClick(product));
        
        holder.itemView.setOnLongClickListener(v -> {
            longListener.onItemLongClick(product);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return productList.size();
    }

    public static class ProductViewHolder extends RecyclerView.ViewHolder {
        TextView tvProdName, tvProdPrice, tvProdStock, tvSelectedCount;

        public ProductViewHolder(@NonNull View itemView) {
            super(itemView);
            tvProdName = itemView.findViewById(R.id.tvProdName);
            tvProdPrice = itemView.findViewById(R.id.tvProdPrice);
            tvProdStock = itemView.findViewById(R.id.tvProdStock);
            tvSelectedCount = itemView.findViewById(R.id.tvSelectedCount);
        }
    }
}