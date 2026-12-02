package com.example.uas_pemrograman_mobile;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class TambahProdukActivity extends AppCompatActivity {

    private EditText etNamaMenu, etHarga, etStok, etMinStock;
    private Button btnSimpanProduk, btnPlusStok, btnMinusStok, btnPlusMinStok, btnMinusMinStok;
    private TextView tvTitle, tvMinStockValue;
    private ImageView btnBack;
    private RadioGroup rgKategori;
    private RadioButton rbMakanan, rbMinuman, rbSnack;
    private View navBeranda, navKasir, navKeranjang, navLaporan;

    private boolean isEditMode = false;
    private String productDocId = null;

    private static final String TAG = "TambahProdukActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tambah_product);

        // Binding UI Utama
        btnBack = findViewById(R.id.btnBack);
        tvTitle = findViewById(R.id.tvTitle);
        etNamaMenu = findViewById(R.id.etNamaMenu);
        etHarga = findViewById(R.id.etHarga);
        etStok = findViewById(R.id.etStok);
        etMinStock = findViewById(R.id.etMinStock);
        tvMinStockValue = findViewById(R.id.tvMinStockValue);
        rgKategori = findViewById(R.id.rgKategori);
        rbMakanan = findViewById(R.id.rbMakanan);
        rbMinuman = findViewById(R.id.rbMinuman);
        rbSnack = findViewById(R.id.rbSnack);
        
        btnSimpanProduk = findViewById(R.id.btnSimpanProduk);
        btnPlusStok = findViewById(R.id.btnPlusStok);
        btnMinusStok = findViewById(R.id.btnMinusStok);
        btnPlusMinStok = findViewById(R.id.btnPlusMinStok);
        btnMinusMinStok = findViewById(R.id.btnMinusMinStok);

        // Binding Navigasi Bawah
        navBeranda = findViewById(R.id.navBeranda);
        navKasir = findViewById(R.id.navKasir);
        navKeranjang = findViewById(R.id.navKeranjang);
        navLaporan = findViewById(R.id.navLaporan);

        setupListeners();

        // Mode Edit
        if (getIntent().hasExtra("docId") || getIntent().hasExtra("id")) {
            isEditMode = true;
            if (getIntent().hasExtra("docId")) {
                productDocId = getIntent().getStringExtra("docId");
            } else {
                productDocId = String.valueOf(getIntent().getIntExtra("id", -1));
            }
            tvTitle.setText("Edit Produk");
            etNamaMenu.setText(getIntent().getStringExtra("name"));
            etHarga.setText(String.format("%.0f", getIntent().getDoubleExtra("price", 0)));
            etStok.setText(String.valueOf(getIntent().getIntExtra("stock", 0)));
            etMinStock.setText(String.valueOf(getIntent().getIntExtra("min_stock", 10)));
            tvMinStockValue.setText(etMinStock.getText().toString());
            
            String category = getIntent().getStringExtra("category");
            if ("Makanan".equalsIgnoreCase(category)) rbMakanan.setChecked(true);
            else if ("Minuman".equalsIgnoreCase(category)) rbMinuman.setChecked(true);
            else if ("Snack".equalsIgnoreCase(category)) rbSnack.setChecked(true);
            
            btnSimpanProduk.setText("+ Update Barang");
        }
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        
        btnPlusStok.setOnClickListener(v -> adjustValue(etStok, 1));
        btnMinusStok.setOnClickListener(v -> adjustValue(etStok, -1));
        
        btnPlusMinStok.setOnClickListener(v -> {
            adjustValue(etMinStock, 1);
            tvMinStockValue.setText(etMinStock.getText().toString());
        });
        btnMinusMinStok.setOnClickListener(v -> {
            adjustValue(etMinStock, -1);
            tvMinStockValue.setText(etMinStock.getText().toString());
        });

        navBeranda.setOnClickListener(v -> { startActivity(new Intent(this, DashboardActivity.class)); finish(); });
        navKasir.setOnClickListener(v -> { startActivity(new Intent(this, MainActivity.class)); finish(); });
        navLaporan.setOnClickListener(v -> { startActivity(new Intent(this, LaporanActivity.class)); finish(); });
        navKeranjang.setOnClickListener(v -> { startActivity(new Intent(this, CheckoutActivity.class)); finish(); });

        btnSimpanProduk.setOnClickListener(v -> simpanData());
    }

    private void adjustValue(EditText et, int amount) {
        try {
            String txt = et.getText().toString();
            int current = txt.isEmpty() ? 0 : Integer.parseInt(txt);
            int result = Math.max(0, current + amount);
            et.setText(String.valueOf(result));
        } catch (Exception e) { et.setText("0"); }
    }

    private void simpanData() {
        final String nama = etNamaMenu.getText().toString().trim();
        final String hargaStr = etHarga.getText().toString().trim();
        final String stokStr = etStok.getText().toString().trim();
        final String minStockStr = etMinStock.getText().toString().trim();
        
        int selectedId = rgKategori.getCheckedRadioButtonId();
        RadioButton rbSelected = findViewById(selectedId);
        final String kategori = (rbSelected != null) ? rbSelected.getText().toString() : "Minuman";

        if (nama.isEmpty() || hargaStr.isEmpty()) {
            Toast.makeText(this, "Nama dan Harga wajib diisi!", Toast.LENGTH_SHORT).show();
            return;
        }

        double harga = Double.parseDouble(hargaStr);
        int stok = stokStr.isEmpty() ? 0 : Integer.parseInt(stokStr);
        int minStock = minStockStr.isEmpty() ? 10 : Integer.parseInt(minStockStr);

        btnSimpanProduk.setEnabled(false);
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        Map<String, Object> data = new HashMap<>();
        data.put("name", nama);
        data.put("price", harga);
        data.put("category", kategori);
        data.put("stock", stok);
        data.put("min_stock", minStock);

        if (isEditMode && productDocId != null) {
            db.collection("products").document(productDocId)
                    .set(data)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(this, "Produk berhasil diperbarui", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        btnSimpanProduk.setEnabled(true);
                        Log.e(TAG, "Gagal update produk", e);
                        Toast.makeText(this, "Gagal update: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        } else {
            db.collection("products")
                    .add(data)
                    .addOnSuccessListener(documentReference -> {
                        Toast.makeText(this, "Produk berhasil ditambahkan", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        btnSimpanProduk.setEnabled(true);
                        Log.e(TAG, "Gagal tambah produk", e);
                        Toast.makeText(this, "Gagal tambah: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        }
    }
}
