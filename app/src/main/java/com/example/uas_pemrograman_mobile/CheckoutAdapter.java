package com.example.uas_pemrograman_mobile;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class CheckoutAdapter extends RecyclerView.Adapter<CheckoutAdapter.ViewHolder> {

    private List<Product> cartList;
    private OnCartChangeListener listener;

    public interface OnCartChangeListener {
        void onQuantityChanged();
        void onItemRemoved(int position);
    }

    public CheckoutAdapter(List<Product> cartList, OnCartChangeListener listener) {
        this.cartList = cartList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_checkout, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Product product = cartList.get(position);
        holder.tvCheckoutName.setText(product.getName());
        holder.tvCheckoutPrice.setText("Rp " + String.format("%.0f", product.getPrice()));
        holder.tvCheckoutQty.setText(String.valueOf(product.getSelectedCount()));

        holder.btnPlus.setOnClickListener(v -> {
            if (product.getSelectedCount() < product.getStock()) {
                product.setSelectedCount(product.getSelectedCount() + 1);
                holder.tvCheckoutQty.setText(String.valueOf(product.getSelectedCount()));
                if (listener != null) listener.onQuantityChanged();
            }
        });

        holder.btnMinus.setOnClickListener(v -> {
            if (product.getSelectedCount() > 1) {
                product.setSelectedCount(product.getSelectedCount() - 1);
                holder.tvCheckoutQty.setText(String.valueOf(product.getSelectedCount()));
                if (listener != null) listener.onQuantityChanged();
            } else {
                // If quantity reaches 0 or minus from 1, we could remove it
                product.setSelectedCount(0);
                cartList.remove(position);
                notifyItemRemoved(position);
                notifyItemRangeChanged(position, cartList.size());
                if (listener != null) {
                    listener.onItemRemoved(position);
                    listener.onQuantityChanged();
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return cartList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvCheckoutName, tvCheckoutPrice, tvCheckoutQty;
        ImageButton btnMinus, btnPlus;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCheckoutName = itemView.findViewById(R.id.tvCheckoutName);
            tvCheckoutPrice = itemView.findViewById(R.id.tvCheckoutPrice);
            tvCheckoutQty = itemView.findViewById(R.id.tvCheckoutQty);
            btnMinus = itemView.findViewById(R.id.btnMinus);
            btnPlus = itemView.findViewById(R.id.btnPlus);
        }
    }
}
