package com.example.uas_pemrograman_mobile;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private EditText etSearch;
    private View navBeranda, navKasir, navKeranjang, navLaporan;
    private TextView tvCartBadge;
    private RecyclerView rvProducts;
    private Button btnCatSemua, btnCatMakanan, btnCatMinuman, btnCatSnack;

    private List<Product> allProductsList = new ArrayList<>();
    private List<Product> filteredList = new ArrayList<>();
    private ProductAdapter adapter;

    private int cartCount = 0;
    private double totalBelanja = 0;
    private String currentCategory = "Semua";

    private static final String TAG = "MainActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etSearch = findViewById(R.id.etSearch);
        rvProducts = findViewById(R.id.rvProducts);
        tvCartBadge = findViewById(R.id.tvCartBadge);
        
        btnCatSemua = findViewById(R.id.btnCatSemua);
        btnCatMakanan = findViewById(R.id.btnCatMakanan);
        btnCatMinuman = findViewById(R.id.btnCatMinuman);
        btnCatSnack = findViewById(R.id.btnCatSnack);

        navBeranda = findViewById(R.id.navBeranda);
        navKasir = findViewById(R.id.navKasir);
        navKeranjang = findViewById(R.id.navKeranjang);
        navLaporan = findViewById(R.id.navLaporan);

        setupNavigation();

        rvProducts.setLayoutManager(new GridLayoutManager(this, 2));
        adapter = new ProductAdapter(this, filteredList, 
            product -> { 
                if (product.getStock() > product.getSelectedCount()) {
                    product.setSelectedCount(product.getSelectedCount() + 1);
                    cartCount++;
                    totalBelanja += product.getPrice();
                    tvCartBadge.setVisibility(View.VISIBLE);
                    tvCartBadge.setText(String.valueOf(cartCount));
                    adapter.notifyDataSetChanged();
                } else {
                    Toast.makeText(MainActivity.this, "Stok habis!", Toast.LENGTH_SHORT).show();
                }
            }, 
            product -> { 
                showOptionsDialog(product);
            }
        );
        rvProducts.setAdapter(adapter);

        loadProducts();

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { filterSearch(s.toString()); }
            @Override public void afterTextChanged(Editable s) {}
        });

        btnCatSemua.setOnClickListener(v -> filterCategory("Semua"));
        btnCatMakanan.setOnClickListener(v -> filterCategory("Makanan"));
        btnCatMinuman.setOnClickListener(v -> filterCategory("Minuman"));
        btnCatSnack.setOnClickListener(v -> filterCategory("Snack"));
    }

    private void setupNavigation() {
        Animation anim = AnimationUtils.loadAnimation(this, R.anim.nav_click);

        navBeranda.setOnClickListener(v -> {
            v.startAnimation(anim);
            v.postDelayed(() -> {
                startActivity(new Intent(this, DashboardActivity.class));
                finish();
            }, 200);
        });
        
        navKasir.setOnClickListener(v -> v.startAnimation(anim));

        navKeranjang.setOnClickListener(v -> {
            v.startAnimation(anim);
            v.postDelayed(() -> {
                ArrayList<Product> cartList = new ArrayList<>();
                for (Product p : allProductsList) {
                    if (p.getSelectedCount() > 0) cartList.add(p);
                }
                Intent intent = new Intent(this, CheckoutActivity.class);
                intent.putExtra("TOTAL_HARGA", totalBelanja);
                intent.putExtra("CART_LIST", (Serializable) cartList);
                startActivity(intent);
            }, 200);
        });

        navLaporan.setOnClickListener(v -> {
            v.startAnimation(anim);
            v.postDelayed(() -> {
                startActivity(new Intent(this, LaporanActivity.class));
            }, 200);
        });
    }

    private void showOptionsDialog(Product product) {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this, R.style.BottomSheetDialogTheme);
        View view = getLayoutInflater().inflate(R.layout.layout_product_options, null);

        TextView tvName = view.findViewById(R.id.tvOptionProductName);
        TextView tvPrice = view.findViewById(R.id.tvOptionProductPrice);
        TextView tvDetail = view.findViewById(R.id.tvOptionProductDetail);
        View btnEdit = view.findViewById(R.id.btnOptionEdit);
        View btnDelete = view.findViewById(R.id.btnOptionDelete);
        Button btnCancel = view.findViewById(R.id.btnOptionCancel);

        tvName.setText(product.getName());
        tvPrice.setText("Rp " + String.format("%,.0f", product.getPrice()).replace(',', '.'));
        tvDetail.setText(product.getCategory() + " • stok " + product.getStock());

        btnEdit.setOnClickListener(v -> {
            bottomSheetDialog.dismiss();
            Intent intent = new Intent(this, TambahProdukActivity.class);
            intent.putExtra("docId", product.getDocId());
            intent.putExtra("id", product.getId());
            intent.putExtra("name", product.getName());
            intent.putExtra("price", product.getPrice());
            intent.putExtra("category", product.getCategory());
            intent.putExtra("stock", product.getStock());
            intent.putExtra("min_stock", product.getMinStock());
            startActivity(intent);
        });

        btnDelete.setOnClickListener(v -> {
            bottomSheetDialog.dismiss();
            new AlertDialog.Builder(this)
                .setTitle("Hapus Barang")
                .setMessage("Apakah Anda yakin ingin menghapus " + product.getName() + "?")
                .setPositiveButton("Hapus", (dialog, which) -> deleteProduct(product.getDocId()))
                .setNegativeButton("Batal", null)
                .show();
        });

        btnCancel.setOnClickListener(v -> bottomSheetDialog.dismiss());

        bottomSheetDialog.setContentView(view);
        bottomSheetDialog.show();
    }

    private void deleteProduct(String docId) {
        FirebaseFirestore.getInstance().collection("products").document(docId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Berhasil dihapus", Toast.LENGTH_SHORT).show();
                    loadProducts();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Gagal hapus", e);
                    Toast.makeText(this, "Gagal hapus: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void loadProducts() {
        FirebaseFirestore.getInstance().collection("products")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    allProductsList.clear();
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
                        allProductsList.add(p);
                    }
                    filterCategory(currentCategory);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Gagal ambil data Firestore", e);
                    Toast.makeText(this, "Gagal ambil data: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void filterSearch(String text) {
        filteredList.clear();
        for (Product item : allProductsList) {
            if (item.getName().toLowerCase().contains(text.toLowerCase())) filteredList.add(item);
        }
        adapter.notifyDataSetChanged();
    }

    private void filterCategory(String category) {
        currentCategory = category;
        filteredList.clear();
        for (Product item : allProductsList) {
            if (category.equals("Semua") || item.getCategory().equalsIgnoreCase(category)) filteredList.add(item);
        }
        adapter.notifyDataSetChanged();
        updateCategoryButtonsUI(category);
    }

    private void updateCategoryButtonsUI(String selectedCategory) {
        btnCatSemua.setBackgroundResource(R.drawable.bg_cat_unselected);
        btnCatSemua.setTextColor(Color.parseColor("#BCAAA4"));

        btnCatMinuman.setBackgroundResource(R.drawable.bg_cat_unselected);
        btnCatMinuman.setTextColor(Color.parseColor("#BCAAA4"));

        btnCatMakanan.setBackgroundResource(R.drawable.bg_cat_unselected);
        btnCatMakanan.setTextColor(Color.parseColor("#BCAAA4"));

        btnCatSnack.setBackgroundResource(R.drawable.bg_cat_unselected);
        btnCatSnack.setTextColor(Color.parseColor("#BCAAA4"));

        if (selectedCategory.equals("Semua")) {
            btnCatSemua.setBackgroundResource(R.drawable.bg_cat_selected);
            btnCatSemua.setTextColor(Color.WHITE);
        } else if (selectedCategory.equals("Minuman")) {
            btnCatMinuman.setBackgroundResource(R.drawable.bg_cat_selected);
            btnCatMinuman.setTextColor(Color.WHITE);
        } else if (selectedCategory.equals("Makanan")) {
            btnCatMakanan.setBackgroundResource(R.drawable.bg_cat_selected);
            btnCatMakanan.setTextColor(Color.WHITE);
        } else if (selectedCategory.equals("Snack")) {
            btnCatSnack.setBackgroundResource(R.drawable.bg_cat_selected);
            btnCatSnack.setTextColor(Color.WHITE);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProducts();
        cartCount = 0;
        totalBelanja = 0;
        tvCartBadge.setText("0");
        tvCartBadge.setVisibility(View.GONE);
    }
}
