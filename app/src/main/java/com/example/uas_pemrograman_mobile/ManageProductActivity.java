package com.example.uas_pemrograman_mobile;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class ManageProductActivity extends AppCompatActivity {

    private TextView tvTotalProduk, tvLowStockCount;
    private CardView cvWarningBadge, btnTambahProduk;
    private EditText etSearchManage;
    private RecyclerView rvManageProducts;
    
    private List<Product> allProducts = new ArrayList<>();
    private List<Product> filteredProducts = new ArrayList<>();
    private ManageProductAdapter adapter;

    private static final String TAG = "ManageProductActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_product);

        tvTotalProduk = findViewById(R.id.tvTotalProduk);
        tvLowStockCount = findViewById(R.id.tvLowStockCount);
        cvWarningBadge = findViewById(R.id.cvWarningBadge);
        btnTambahProduk = findViewById(R.id.btnTambahProduk);
        etSearchManage = findViewById(R.id.etSearchManage);
        rvManageProducts = findViewById(R.id.rvManageProducts);

        rvManageProducts.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ManageProductAdapter(this, filteredProducts, new ManageProductAdapter.OnProductActionListener() {
            @Override
            public void onEdit(Product product) {
                Intent intent = new Intent(ManageProductActivity.this, TambahProdukActivity.class);
                intent.putExtra("docId", product.getDocId());
                intent.putExtra("id", product.getId());
                intent.putExtra("name", product.getName());
                intent.putExtra("price", product.getPrice());
                intent.putExtra("category", product.getCategory());
                intent.putExtra("stock", product.getStock());
                intent.putExtra("min_stock", product.getMinStock());
                startActivity(intent);
            }

            @Override
            public void onDelete(Product product) {
                new AlertDialog.Builder(ManageProductActivity.this)
                        .setTitle("Hapus Produk")
                        .setMessage("Apakah Anda yakin ingin menghapus " + product.getName() + "?")
                        .setPositiveButton("Hapus", (dialog, which) -> deleteProduct(product.getDocId()))
                        .setNegativeButton("Batal", null)
                        .show();
            }
        });
        rvManageProducts.setAdapter(adapter);

        btnTambahProduk.setOnClickListener(v -> startActivity(new Intent(this, TambahProdukActivity.class)));

        etSearchManage.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { filter(s.toString()); }
            @Override public void afterTextChanged(Editable s) {}
        });

        loadProducts();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProducts();
    }

    private void loadProducts() {
        FirebaseFirestore.getInstance().collection("products")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    allProducts.clear();
                    int lowStockCount = 0;
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        String name = doc.getString("name");
                        Double priceObj = doc.getDouble("price");
                        String category = doc.getString("category");
                        Long stockObj = doc.getLong("stock");
                        Long minStockObj = doc.getLong("min_stock");

                        double price = priceObj != null ? priceObj : 0.0;
                        int stock = stockObj != null ? stockObj.intValue() : 0;
                        int minStock = minStockObj != null ? minStockObj.intValue() : 0;

                        Product p = new Product(doc.getId(), name != null ? name : "", price,
                                category != null ? category : "", stock, minStock);
                        allProducts.add(p);
                        if (p.getStock() <= p.getMinStock()) lowStockCount++;
                    }

                    tvTotalProduk.setText(allProducts.size() + " produk terdaftar");
                    if (lowStockCount > 0) {
                        cvWarningBadge.setVisibility(View.VISIBLE);
                        tvLowStockCount.setText(lowStockCount + " stok menipis");
                    } else {
                        cvWarningBadge.setVisibility(View.GONE);
                    }

                    filter(etSearchManage.getText().toString());
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Gagal memuat data produk", e);
                    Toast.makeText(this, "Gagal memuat data: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void filter(String query) {
        filteredProducts.clear();
        for (Product p : allProducts) {
            if (p.getName().toLowerCase().contains(query.toLowerCase())) {
                filteredProducts.add(p);
            }
        }
        adapter.notifyDataSetChanged();
    }

    private void deleteProduct(String docId) {
        FirebaseFirestore.getInstance().collection("products").document(docId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Berhasil dihapus", Toast.LENGTH_SHORT).show();
                    loadProducts();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Gagal hapus produk", e);
                    Toast.makeText(this, "Gagal hapus: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}
