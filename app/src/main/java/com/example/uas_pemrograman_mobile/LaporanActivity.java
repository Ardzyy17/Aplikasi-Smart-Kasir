package com.example.uas_pemrograman_mobile;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class LaporanActivity extends AppCompatActivity {

    private TextView tvTotalOmzet, tvCountTrans, tvAvgTrans, tvDateLaporan;
    private LinearLayout llBestSeller, llHistory;
    private View btnFilterTanggal;
    private Calendar calendarFilter = Calendar.getInstance();

    private static final String TAG = "LaporanActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_laporan);

        tvTotalOmzet = findViewById(R.id.tvTotalOmzet);
        tvCountTrans = findViewById(R.id.tvCountTrans);
        tvAvgTrans = findViewById(R.id.tvAvgTrans);
        tvDateLaporan = findViewById(R.id.tvDateLaporan);
        llBestSeller = findViewById(R.id.llBestSeller);
        llHistory = findViewById(R.id.llHistory);
        btnFilterTanggal = findViewById(R.id.btnFilterTanggal);

        setupNavigation();
        
        updateDateLabel();
        
        btnFilterTanggal.setOnClickListener(v -> showDatePicker());
        
        fetchFromServer();
    }

    private void updateDateLabel() {
        SimpleDateFormat sdf = new SimpleDateFormat("EEEE, d MMMM yyyy", new Locale("id", "ID"));
        tvDateLaporan.setText(sdf.format(calendarFilter.getTime()));
    }

    private void showDatePicker() {
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            calendarFilter.set(Calendar.YEAR, year);
            calendarFilter.set(Calendar.MONTH, month);
            calendarFilter.set(Calendar.DAY_OF_MONTH, dayOfMonth);
            updateDateLabel();
            fetchFromServer();
        }, calendarFilter.get(Calendar.YEAR), calendarFilter.get(Calendar.MONTH), calendarFilter.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void fetchFromServer() {
        Calendar cal = (Calendar) calendarFilter.clone();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        Date startOfDay = cal.getTime();

        cal.add(Calendar.DAY_OF_MONTH, 1);
        Date endOfDay = cal.getTime();

        FirebaseFirestore.getInstance().collection("transactions")
                .whereGreaterThanOrEqualTo("timestamp", startOfDay)
                .whereLessThan("timestamp", endOfDay)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    updateUI(queryDocumentSnapshots.getDocuments());
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Gagal mengambil data laporan dari Firestore", e);
                    Toast.makeText(this, "Gagal konek server (Laporan): " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void updateUI(List<DocumentSnapshot> transactions) {
        try {
            double calculatedTotal = 0;
            for (DocumentSnapshot doc : transactions) {
                Double totalObj = doc.getDouble("total");
                if (totalObj != null) calculatedTotal += totalObj;
            }

            tvTotalOmzet.setText("Rp " + formatMoney(calculatedTotal));
            tvCountTrans.setText(transactions.size() + "x");
            if (!transactions.isEmpty()) {
                tvAvgTrans.setText("Rp " + formatMoney(calculatedTotal / transactions.size()));
            } else {
                tvAvgTrans.setText("Rp 0");
            }
            
            populateHistory(transactions);
            populateBestSellers(calculateRealBestSellers(transactions));
        } catch (Exception e) { 
            Log.e(TAG, "Update UI Error: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> calculateRealBestSellers(List<DocumentSnapshot> transactions) {
        Map<String, Map<String, Object>> map = new HashMap<>();

        for (DocumentSnapshot doc : transactions) {
            List<Map<String, Object>> items = (List<Map<String, Object>>) doc.get("items");
            if (items == null) continue;

            for (Map<String, Object> item : items) {
                String name = (String) item.get("name");
                if (name == null) name = "Produk";

                Long qtyObj = item.get("qty") instanceof Long ? (Long) item.get("qty") : null;
                int qty = qtyObj != null ? qtyObj.intValue() : (item.get("qty") instanceof Double ? ((Double) item.get("qty")).intValue() : (item.get("qty") instanceof Integer ? (Integer) item.get("qty") : 0));

                Double subObj = item.get("subtotal") instanceof Double ? (Double) item.get("subtotal") : null;
                double sub = subObj != null ? subObj : 0.0;

                if (map.containsKey(name)) {
                    Map<String, Object> obj = map.get(name);
                    int currentSold = (int) obj.get("sold");
                    double currentTotal = (double) obj.get("total");
                    obj.put("sold", currentSold + qty);
                    obj.put("total", currentTotal + sub);
                } else {
                    Map<String, Object> obj = new HashMap<>();
                    obj.put("name", name);
                    obj.put("sold", qty);
                    obj.put("total", sub);
                    map.put(name, obj);
                }
            }
        }

        List<Map<String, Object>> list = new ArrayList<>(map.values());
        Collections.sort(list, (a, b) -> {
            int soldA = (int) a.get("sold");
            int soldB = (int) b.get("sold");
            return Integer.compare(soldB, soldA);
        });

        return list;
    }

    private void populateBestSellers(List<Map<String, Object>> bestSellers) {
        llBestSeller.removeAllViews();
        if (bestSellers == null || bestSellers.isEmpty()) return;

        int maxSold = (int) bestSellers.get(0).get("sold");
        if (maxSold <= 0) maxSold = 1;

        int limit = Math.min(bestSellers.size(), 4);
        for (int i = 0; i < limit; i++) {
            Map<String, Object> obj = bestSellers.get(i);
            View v = getLayoutInflater().inflate(R.layout.item_best_seller, llBestSeller, false);
            
            ((TextView) v.findViewById(R.id.tvRank)).setText(String.valueOf(i + 1));
            String name = (String) obj.get("name");
            ((TextView) v.findViewById(R.id.tvProductName)).setText(name);

            double total = (double) obj.get("total");
            ((TextView) v.findViewById(R.id.tvProductOmzet)).setText("Rp " + formatMoney(total));

            int sold = (int) obj.get("sold");
            ((TextView) v.findViewById(R.id.tvProductSold)).setText(sold + " terjual");

            ProgressBar pb = v.findViewById(R.id.pbBestSeller);
            pb.setProgress((int) (((double) sold / Math.max(1, maxSold)) * 100));
            
            // Tambahkan Emoji
            LinearLayout iconLayout = (LinearLayout) v.findViewById(R.id.ivProductIcon).getParent();
            v.findViewById(R.id.ivProductIcon).setVisibility(View.GONE);
            TextView tvIcon = new TextView(this);
            tvIcon.setText(getEmoji(name != null ? name : ""));
            tvIcon.setTextSize(22);
            iconLayout.addView(tvIcon, 1);
            
            llBestSeller.addView(v);
        }
    }

    @SuppressWarnings("unchecked")
    private void populateHistory(List<DocumentSnapshot> transactions) {
        llHistory.removeAllViews();
        if (transactions == null) return;

        for (DocumentSnapshot doc : transactions) {
            View v = getLayoutInflater().inflate(R.layout.item_trans_dashboard, llHistory, false);
            
            String docIdShort = doc.getId().length() > 6 ? doc.getId().substring(0, 6).toUpperCase() : doc.getId().toUpperCase();
            String dateVal = doc.getString("date");
            if (dateVal == null) dateVal = "";

            String displayTime = "00.00";
            if (dateVal.length() >= 16) {
                displayTime = dateVal.substring(11, 16).replace(":", ".");
            }

            ((TextView) v.findViewById(R.id.tvTrxId)).setText("TRX-" + docIdShort);
            ((TextView) v.findViewById(R.id.tvTime)).setText(" • " + displayTime);

            Double totalObj = doc.getDouble("total");
            double total = totalObj != null ? totalObj : 0.0;
            ((TextView) v.findViewById(R.id.tvAmount)).setText("Rp " + formatMoney(total));

            ImageView ivTrxLogo = v.findViewById(R.id.ivTrxLogo);
            StringBuilder summary = new StringBuilder();

            List<Map<String, Object>> itemsArray = (List<Map<String, Object>>) doc.get("items");
            if (itemsArray != null && !itemsArray.isEmpty()) {
                String firstName = (String) itemsArray.get(0).get("name");
                if (firstName == null) firstName = "";
                firstName = firstName.toLowerCase();

                if (firstName.contains("nasi") || firstName.contains("mie") || firstName.contains("makan") || firstName.contains("roti")) {
                    ivTrxLogo.setImageResource(R.drawable.ic_coffee);
                    ivTrxLogo.setColorFilter(Color.parseColor("#BB6B24"));
                } else {
                    ivTrxLogo.setImageResource(R.drawable.ic_coffee);
                    ivTrxLogo.setColorFilter(Color.parseColor("#8D6E63"));
                }

                for (Map<String, Object> item : itemsArray) {
                    String itemName = (String) item.get("name");
                    Long qtyObj = item.get("qty") instanceof Long ? (Long) item.get("qty") : null;
                    int qty = qtyObj != null ? qtyObj.intValue() : (item.get("qty") instanceof Double ? ((Double) item.get("qty")).intValue() : (item.get("qty") instanceof Integer ? (Integer) item.get("qty") : 0));
                    summary.append(getEmoji(itemName != null ? itemName : "")).append(" x").append(qty).append("  ");
                }
            }
            ((TextView) v.findViewById(R.id.tvItemsPreview)).setText(summary.toString().trim());
            v.setOnClickListener(click -> showReceiptDialog(doc));
            llHistory.addView(v);
        }
    }

    @SuppressWarnings("unchecked")
    private void showReceiptDialog(DocumentSnapshot doc) {
        BottomSheetDialog dialog = new BottomSheetDialog(this, R.style.BottomSheetDialogTheme);
        View view = getLayoutInflater().inflate(R.layout.layout_receipt_modal, null);
        try {
            String docIdShort = doc.getId().length() > 6 ? doc.getId().substring(0, 6).toUpperCase() : doc.getId().toUpperCase();
            ((TextView) view.findViewById(R.id.tvReceiptId)).setText("TRX-" + docIdShort);
            ((TextView) view.findViewById(R.id.tvReceiptDate)).setText(doc.getString("date"));
            LinearLayout llItems = view.findViewById(R.id.llReceiptItems);

            List<Map<String, Object>> itemsArray = (List<Map<String, Object>>) doc.get("items");
            if (itemsArray != null) {
                for (Map<String, Object> item : itemsArray) {
                    View row = getLayoutInflater().inflate(R.layout.item_receipt_row, llItems, false);
                    String name = (String) item.get("name");
                    Long qtyObj = item.get("qty") instanceof Long ? (Long) item.get("qty") : null;
                    int qty = qtyObj != null ? qtyObj.intValue() : (item.get("qty") instanceof Double ? ((Double) item.get("qty")).intValue() : (item.get("qty") instanceof Integer ? (Integer) item.get("qty") : 0));
                    Double subObj = item.get("subtotal") instanceof Double ? (Double) item.get("subtotal") : null;
                    double sub = subObj != null ? subObj : 0.0;

                    ((TextView) row.findViewById(R.id.tvItemName)).setText(name);
                    ((TextView) row.findViewById(R.id.tvItemQty)).setText(qty + "x");
                    ((TextView) row.findViewById(R.id.tvItemSubtotal)).setText("Rp " + formatMoney(sub));
                    llItems.addView(row);
                }
            }
            Double totalObj = doc.getDouble("total");
            double total = totalObj != null ? totalObj : 0.0;
            ((TextView) view.findViewById(R.id.tvReceiptTotal)).setText("Rp " + formatMoney(total));
        } catch (Exception e) { e.printStackTrace(); }
        view.findViewById(R.id.btnReceiptClose).setOnClickListener(v -> dialog.dismiss());
        dialog.setContentView(view);
        dialog.show();
    }

    private String getEmoji(String name) {
        name = name.toLowerCase();
        if (name.contains("kopi") || name.contains("susu") || name.contains("teh")) return "☕";
        if (name.contains("nasi") || name.contains("mie") || name.contains("makan")) return "🍜";
        if (name.contains("roti") || name.contains("bakar") || name.contains("snack")) return "🍞";
        return "📦";
    }

    private void setupNavigation() {
        findViewById(R.id.navBeranda).setOnClickListener(v -> { startActivity(new Intent(this, DashboardActivity.class)); finish(); });
        findViewById(R.id.navKasir).setOnClickListener(v -> { startActivity(new Intent(this, MainActivity.class)); finish(); });
        findViewById(R.id.navKeranjang).setOnClickListener(v -> { startActivity(new Intent(this, CheckoutActivity.class)); finish(); });
    }

    private String formatMoney(double amount) {
        return String.format(Locale.US, "%,.0f", amount).replace(',', '.');
    }
}
