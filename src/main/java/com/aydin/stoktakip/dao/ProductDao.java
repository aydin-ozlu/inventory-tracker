package com.aydin.stoktakip.dao;

import com.aydin.stoktakip.domain.Product;

import java.sql.*;
import java.util.*;

public class ProductDao {

    public Optional<Product> findById(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id,name,stock,price_cents,version FROM products WHERE id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public Optional<Product> findByName(Connection c, String name) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id,name,stock,price_cents,version FROM products WHERE name=?")) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public List<Product> findAll(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id,name,stock,price_cents,version FROM products ORDER BY id")) {
            try (ResultSet rs = ps.executeQuery()) {
                List<Product> out = new ArrayList<>();
                while (rs.next()) out.add(map(rs));
                return out;
            }
        }
    }

    public Product insert(Connection c, String name, int stock, int priceCents) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO products(name,stock,price_cents) VALUES(?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setInt(2, stock);
            ps.setInt(3, priceCents);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                int id = keys.getInt(1);
                return findById(c, id).orElseThrow();
            }
        }
    }

    public boolean updateStockOptimistic(Connection c, int id, int newStock, int expectedVersion) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE products SET stock=?, version=version+1 WHERE id=? AND version=?")) {
            ps.setInt(1, newStock);
            ps.setInt(2, id);
            ps.setInt(3, expectedVersion);
            return ps.executeUpdate() == 1;
        }
    }

    private static Product map(ResultSet rs) throws SQLException {
        return new Product(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getInt("stock"),
                rs.getInt("price_cents"),
                rs.getInt("version")
        );
    }
}
