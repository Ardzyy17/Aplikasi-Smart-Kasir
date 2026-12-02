package com.example.uas_pemrograman_mobile;

import java.io.Serializable;

public class Product implements Serializable {
    private String docId;
    private int id;
    private String name;
    private double price;
    private String category;
    private int stock;
    private int minStock;
    private int selectedCount = 0; // New field for cart tracking

    public Product() {
        // Required for Firestore deserialization
    }

    public Product(String docId, String name, double price, String category, int stock, int minStock) {
        this.docId = docId;
        try {
            this.id = Integer.parseInt(docId);
        } catch (Exception e) {
            this.id = 0;
        }
        this.name = name;
        this.price = price;
        this.category = category;
        this.stock = stock;
        this.minStock = minStock;
    }

    public Product(int id, String name, double price, String category, int stock, int minStock) {
        this.docId = String.valueOf(id);
        this.id = id;
        this.name = name;
        this.price = price;
        this.category = category;
        this.stock = stock;
        this.minStock = minStock;
    }

    // Getter methods
    public String getDocId() { return docId != null ? docId : String.valueOf(id); }
    public int getId() { return id; }
    public String getName() { return name; }
    public double getPrice() { return price; }
    public String getCategory() { return category; }
    public int getStock() { return stock; }
    public int getMinStock() { return minStock; }
    public int getSelectedCount() { return selectedCount; }

    // Setter methods
    public void setDocId(String docId) { this.docId = docId; }
    public void setStock(int stock) { this.stock = stock; }
    public void setSelectedCount(int selectedCount) { this.selectedCount = selectedCount; }
}
