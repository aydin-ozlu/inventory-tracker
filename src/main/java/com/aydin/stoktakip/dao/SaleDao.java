package com.aydin.stoktakip.dao;

import com.aydin.stoktakip.domain.Sale;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SaleDao {

    public void insert(Connection c, int productId, int qty, int totalCents) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO sales(product_id,qty,total_cents) VALUES(?,?,?)")) {
            ps.setInt(1, productId);
            ps.setInt(2, qty);
            ps.setInt(3, totalCents);
            ps.executeUpdate();
        }
    }

    public List<Sale> findAll(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id, product_id, qty, total_cents, created_at FROM sales ORDER BY id")) {
            try (ResultSet rs = ps.executeQuery()) {
                List<Sale> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(new Sale(
                            rs.getInt("id"),
                            rs.getInt("product_id"),
                            rs.getInt("qty"),
                            rs.getInt("total_cents"),
                            rs.getString("created_at")
                    ));
                }
                return out;
            }
        }
    }
}
