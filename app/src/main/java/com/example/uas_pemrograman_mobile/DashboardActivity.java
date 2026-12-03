package com.example.uas_pemrograman_mobile;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DashboardActivity extends AppCompatActivity {

    private TextView tvGreeting, tvOmzetDashboard, tvCountDashboard;
    private CardView cardKasir, cardKeranjang, cardLaporan, cardTambahProduk, btnCartTop;
    private LinearLayout llStockWarning, llLastTransactions;
    private View navBeranda, navKasir, navKeranjang, navLaporan;
    private View btnKelolaStok;

    private static final String TAG = "DashboardActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        // Binding UI
        tvGreeting = findViewById(R.id.tvGreeting);
        tvOmzetDashboard = findViewById(R.id.tvOmzetDashboard);
        tvCountDashboard = findViewById(R.id.tvCountDashboard);
        
        btnCartTop = findViewById(R.id.btnCartTop);
        cardKasir = findViewById(R.id.cardKasir);
        cardTambahProduk = findViewById(R.id.cardTambahProduk);
        cardLaporan = findViewById(R.id.cardLaporan);
        cardKeranjang = findViewById(R.id.cardKeranjang);
        
        llStockWarning = findViewById(R.id.llStockWarning);
        llLastTransactions = findViewById(R.id.llLastTransactions);
        btnKelolaStok = findViewById(R.id.btnKelolaStok);
        
        navBeranda = findViewById(R.id.navBeranda);
        navKasir = findViewById(R.id.navKasir);
        navKeranjang = findViewById(R.id.navKeranjang);
        navLaporan = findViewById(R.id.navLaporan);

        setupGreeting();
        setupNavigation();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDashboardData();
    }

    private void setupGreeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String greeting = "Selamat Malam,";
        if (hour >= 5 && hour < 12) greeting = "Selamat Pagi,";
        else if (hour >= 12 && hour < 15) greeting = "Selamat Siang,";
        else if (hour >= 15 && hour < 18) greeting = "Selamat Sore,";
        tvGreeting.setText(greeting);
    }

    private void setupNavigation() {
        View.OnClickListener toKasir = v -> startActivity(new Intent(this, MainActivity.class));
        View.OnClickListener toTambah = v -> startActivity(new Intent(this, TambahProdukActivity.class));
        View.OnClickListener toLaporan = v -> startActivity(new Intent(this, LaporanActivity.class));
        View.OnClickListener toKeranjang = v -> startActivity(new Intent(this, CheckoutActivity.class));
        View.OnClickListener toManage = v -> startActivity(new Intent(this, ManageProductActivity.class));

        if (btnCartTop != null) btnCartTop.setOnClickListener(toKeranjang);
        cardKasir.setOnClickListener(toKasir);
        navKasir.setOnClickListener(toKasir);
        
        if (cardTambahProduk != null) cardTambahProduk.setOnClickListener(toTambah);
        
        cardLaporan.setOnClickListener(toLaporan);
        navLaporan.setOnClickListener(toLaporan);
        
        cardKeranjang.setOnClickListener(toKeranjang);
        navKeranjang.setOnClickListener(toKeranjang);

        if (btnKelolaStok != null) {
            btnKelolaStok.setOnClickListener(toManage);
        }
    }

    private void loadDashboardData() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        // Filter untuk Omzet Hari Ini (Mulai dari jam 00:00 hari ini)
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        Date startOfToday = cal.getTime();

        // 1. Fetch Transaksi
        db.collection("transactions")
                .whereGreaterThanOrEqualTo("timestamp", startOfToday)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    double totalOmzet = 0;
                    List<DocumentSnapshot> transactionsList = queryDocumentSnapshots.getDocuments();

                    for (DocumentSnapshot doc : transactionsList) {
                        Double totalObj = doc.getDouble("total");
                        if (totalObj != null) totalOmzet += totalObj;
                    }

                    tvOmzetDashboard.setText("Rp " + String.format(Locale.US, "%,.0f", totalOmzet).replace(',', '.'));
                    tvCountDashboard.setText(transactionsList.size() + " transaksi selesai");

                    populateTransactions(transactionsList);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Gagal muat data transaksi", e);
                    tvOmzetDashboard.setText("Rp 0");
                    tvCountDashboard.setText("0 transaksi");
                });

        // 2. Fetch Stok Produk
        db.collection("products")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    populateStockWarnings(queryDocumentSnapshots.getDocuments());
                })
                .addOnFailureListener(e -> Log.e(TAG, "Gagal muat stok produk", e));
    }

    private void populateStockWarnings(List<DocumentSnapshot> docs) {
        llStockWarning.removeAllViews();
        int count = 0;
        for (DocumentSnapshot doc : docs) {
            String name = doc.getString("name");
            Long stockObj = doc.getLong("stock");
            Long minObj = doc.getLong("min_stock");

            int stock = stockObj != null ? stockObj.intValue() : 0;
            int min = minObj != null ? minObj.intValue() : 0;

            if (stock <= min && count < 2) {
                View view = LayoutInflater.from(this).inflate(R.layout.item_stock_dashboard, llStockWarning, false);
                ((TextView) view.findViewById(R.id.tvStockName)).setText(name != null ? name : "-");
                ((TextView) view.findViewById(R.id.tvStockDetail)).setText("Sisa " + stock + " dari min. " + min);
                llStockWarning.addView(view);
                count++;
            }
        }
    }

    private void populateTransactions(List<DocumentSnapshot> docs) {
        llLastTransactions.removeAllViews();
        int limit = Math.min(docs.size(), 3);
        for (int i = 0; i < limit; i++) {
            DocumentSnapshot doc = docs.get(i);
            View view = LayoutInflater.from(this).inflate(R.layout.item_trans_dashboard, llLastTransactions, false);

            String docIdShort = doc.getId().length() > 6 ? doc.getId().substring(0, 6).toUpperCase() : doc.getId().toUpperCase();
            ((TextView) view.findViewById(R.id.tvTrxId)).setText("TRX-" + docIdShort);

            String dateStr = doc.getString("date");
            if (dateStr == null) dateStr = "";
            String displayTime = dateStr.length() >= 16 ? " • " + dateStr.substring(11, 16).replace(":", ".") : " • 00.00";
            ((TextView) view.findViewById(R.id.tvTime)).setText(displayTime);

            Double totalObj = doc.getDouble("total");
            double total = totalObj != null ? totalObj : 0.0;
            ((TextView) view.findViewById(R.id.tvAmount)).setText("Rp " + String.format(Locale.US, "%,.0f", total).replace(',', '.'));
            llLastTransactions.addView(view);
        }
    }
}
