package com.aydin.stoktakip.domain;

public class Product {
    private int id;
    private String name;
    private int stock;
    private int priceCents;
    private int version;

    public Product(int id, String name, int stock, int priceCents, int version) {
        this.id = id;
        this.name = name;
        this.stock = stock;
        this.priceCents = priceCents;
        this.version = version;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public int getPriceCents() {
        return priceCents;
    }

    public void setPriceCents(int priceCents) {
        this.priceCents = priceCents;
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }
}
