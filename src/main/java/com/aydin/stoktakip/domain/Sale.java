package com.aydin.stoktakip.domain;

public class Sale {
    private int id;
    private int productId;
    private int qty;
    private int total;
    private String createdAt;

    public Sale(int id, int productId, int qty, int total, String createdAt) {
        this.id = id;
        this.productId = productId;
        this.qty = qty;
        this.total = total;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getProductId() {
        return productId;
    }

    public void setProductId(int productId) {
        this.productId = productId;
    }

    public int getQty() {
        return qty;
    }

    public void setQty(int qty) {
        this.qty = qty;
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
}
