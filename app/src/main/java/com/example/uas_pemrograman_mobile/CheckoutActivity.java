package com.example.uas_pemrograman_mobile;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CheckoutActivity extends AppCompatActivity {

    private TextView tvTotalHarga, tvKembalian, tvCartSummary, tvSubtotalValue, tvSubtotalLabel, tvLabelKembalian;
    private EditText etUangBayar;
    private Button btnBayar;
    private TextView btnHapusSemua;
    private LinearLayout layoutEmptyCart;
    private View layoutFullCart;
    private CardView cvStatusBayar;

    private double totalHarga = 0;
    private double kembalian = 0;
    private double uangBayar = 0;
    private List<Product> cartList;

    private static final String TAG = "CheckoutActivity";

    @Override
    @SuppressWarnings("unchecked")
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_checkout);

        // Receive Data
        totalHarga = getIntent().getDoubleExtra("TOTAL_HARGA", 0);
        cartList = (List<Product>) getIntent().getSerializableExtra("CART_LIST");
        if (cartList == null) cartList = new ArrayList<>();

        // Bind UI
        ImageView btnBack = findViewById(R.id.btnBack);
        Button btnKeKasir = findViewById(R.id.btnKeKasir);
        RecyclerView rvCheckoutItems = findViewById(R.id.rvCheckoutItems);
        
        View navBeranda = findViewById(R.id.navBeranda);
        View navKasir = findViewById(R.id.navKasir);
        View navLaporan = findViewById(R.id.navLaporan);

        tvCartSummary = findViewById(R.id.tvCartSummary);
        btnHapusSemua = findViewById(R.id.btnHapusSemua);
        layoutEmptyCart = findViewById(R.id.layoutEmptyCart);
        layoutFullCart = findViewById(R.id.layoutFullCart);

        tvSubtotalLabel = findViewById(R.id.tvSubtotalLabel);
        tvSubtotalValue = findViewById(R.id.tvSubtotalValue);
        tvTotalHarga = findViewById(R.id.tvTotalHarga);
        
        etUangBayar = findViewById(R.id.etUangBayar);
        cvStatusBayar = findViewById(R.id.cvStatusBayar);
        tvLabelKembalian = findViewById(R.id.tvLabelKembalian);
        tvKembalian = findViewById(R.id.tvKembalian);
        btnBayar = findViewById(R.id.btnBayar);

        setupBottomNavigation(navBeranda, navKasir, navLaporan);

        btnBack.setOnClickListener(v -> finish());
        
        btnKeKasir.setOnClickListener(v -> {
            Intent intent = new Intent(this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });
        
        btnHapusSemua.setOnClickListener(v -> {
            cartList.clear();
            updateUIState();
        });

        // Setup RecyclerView
        rvCheckoutItems.setLayoutManager(new LinearLayoutManager(this));
        CheckoutAdapter adapter = new CheckoutAdapter(cartList, new CheckoutAdapter.OnCartChangeListener() {
            @Override
            public void onQuantityChanged() { recalculateTotal(); }
            @Override
            public void onItemRemoved(int position) { updateUIState(); }
        });
        rvCheckoutItems.setAdapter(adapter);

        etUangBayar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { kalkulasiKembalian(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        btnBayar.setOnClickListener(v -> prosesPembayaran());

        updateUIState();
        recalculateTotal();
    }

    private void setupBottomNavigation(View navBeranda, View navKasir, View navLaporan) {
        navBeranda.setOnClickListener(v -> {
            startActivity(new Intent(this, DashboardActivity.class));
            finish();
        });
        navKasir.setOnClickListener(v -> {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });
        navLaporan.setOnClickListener(v -> {
            startActivity(new Intent(this, LaporanActivity.class));
            finish();
        });
    }

    private void updateUIState() {
        if (cartList.isEmpty()) {
            layoutEmptyCart.setVisibility(View.VISIBLE);
            layoutFullCart.setVisibility(View.GONE);
            btnHapusSemua.setVisibility(View.GONE);
            btnBayar.setVisibility(View.GONE);
            tvCartSummary.setText("Keranjang Kosong");
        } else {
            layoutEmptyCart.setVisibility(View.GONE);
            layoutFullCart.setVisibility(View.VISIBLE);
            btnHapusSemua.setVisibility(View.VISIBLE);
            btnBayar.setVisibility(View.VISIBLE);
            int totalItems = 0;
            for (Product p : cartList) totalItems += p.getSelectedCount();
            tvCartSummary.setText(String.format(Locale.getDefault(), "%d Jenis - %d Item", cartList.size(), totalItems));
        }
    }

    private void recalculateTotal() {
        totalHarga = 0;
        int totalItems = 0;
        for (Product p : cartList) {
            totalHarga += (p.getPrice() * p.getSelectedCount());
            totalItems += p.getSelectedCount();
        }
        String formattedPrice = "Rp " + String.format(Locale.US, "%,.0f", totalHarga).replace(',', '.');
        tvTotalHarga.setText(formattedPrice);
        tvSubtotalValue.setText(formattedPrice);
        tvSubtotalLabel.setText(String.format(Locale.getDefault(), "Subtotal (%d item)", totalItems));
        updateUIState();
        kalkulasiKembalian();
    }

    private void kalkulasiKembalian() {
        String input = etUangBayar.getText().toString();
        if (input.isEmpty()) {
            cvStatusBayar.setCardBackgroundColor(Color.parseColor("#E6DCCF"));
            tvLabelKembalian.setText("Kembalian");
            tvLabelKembalian.setTextColor(Color.GRAY);
            tvKembalian.setText("-");
            btnBayar.setEnabled(false);
        } else {
            try {
                uangBayar = Double.parseDouble(input);
                if (uangBayar < totalHarga) {
                    cvStatusBayar.setCardBackgroundColor(Color.parseColor("#FFEBEE"));
                    tvLabelKembalian.setText("Uang Kurang");
                    tvLabelKembalian.setTextColor(Color.RED);
                    String selisih = "Rp " + String.format(Locale.US, "%,.0f", totalHarga - uangBayar).replace(',', '.');
                    tvKembalian.setText(selisih);
                    tvKembalian.setTextColor(Color.RED);
                    btnBayar.setEnabled(false);
                } else {
                    kembalian = uangBayar - totalHarga;
                    cvStatusBayar.setCardBackgroundColor(Color.parseColor("#E8F5E9"));
                    tvLabelKembalian.setText("Kembalian");
                    tvLabelKembalian.setTextColor(Color.parseColor("#2E7D32"));
                    String kembalianStr = "Rp " + String.format(Locale.US, "%,.0f", kembalian).replace(',', '.');
                    tvKembalian.setText(kembalianStr);
                    tvKembalian.setTextColor(Color.parseColor("#2E7D32"));
                    btnBayar.setEnabled(true);
                }
            } catch (NumberFormatException e) {
                tvKembalian.setText("-");
            }
        }
    }

    private void prosesPembayaran() {
        btnBayar.setEnabled(false);

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        String currentDateTime = sdf.format(new Date());

        List<Map<String, Object>> itemsList = new ArrayList<>();
        for (Product p : cartList) {
            Map<String, Object> itemMap = new HashMap<>();
            itemMap.put("id", p.getDocId());
            itemMap.put("name", p.getName());
            itemMap.put("price", p.getPrice());
            itemMap.put("qty", p.getSelectedCount());
            itemMap.put("subtotal", p.getPrice() * p.getSelectedCount());
            itemsList.add(itemMap);
        }

        Map<String, Object> transactionData = new HashMap<>();
        transactionData.put("total", totalHarga);
        transactionData.put("payment", uangBayar);
        transactionData.put("change_amount", kembalian);
        transactionData.put("method", "Tunai");
        transactionData.put("date", currentDateTime);
        transactionData.put("timestamp", Timestamp.now());
        transactionData.put("items", itemsList);

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        WriteBatch batch = db.batch();

        DocumentReference newTransRef = db.collection("transactions").document();
        batch.set(newTransRef, transactionData);

        for (Product p : cartList) {
            if (p.getDocId() != null && !p.getDocId().isEmpty()) {
                DocumentReference prodRef = db.collection("products").document(p.getDocId());
                batch.update(prodRef, "stock", FieldValue.increment(-p.getSelectedCount()));
            }
        }

        batch.commit()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Transaksi Berhasil (Firebase)", Toast.LENGTH_LONG).show();
                    startActivity(new Intent(this, DashboardActivity.class));
                    finish();
                })
                .addOnFailureListener(e -> {
                    btnBayar.setEnabled(true);
                    Log.e(TAG, "Gagal menyimpan transaksi ke Firebase", e);
                    Toast.makeText(this, "Gagal menyimpan transaksi: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}
