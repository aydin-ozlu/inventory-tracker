package com.aydin.stoktakip.db;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;

public final class Db {
    private static final Logger log = LoggerFactory.getLogger(Db.class);
    private final String url;

    public Db(String url) { this.url = url; }

    public Connection getConnection() throws SQLException {
        Connection c = DriverManager.getConnection(url);
        try (Statement s = c.createStatement()) {
            s.execute("PRAGMA foreign_keys = ON");
            s.execute("PRAGMA busy_timeout = 3000");
        }
        return c;
    }

    public void initAndSeed() throws SQLException {
        try (Connection c = getConnection(); Statement s = c.createStatement()) {
            log.info("Initializing database DDL if not exists");
            s.execute(
            	    "CREATE TABLE IF NOT EXISTS products (" +
            	    "  id INTEGER PRIMARY KEY AUTOINCREMENT, " +
            	    "  name TEXT NOT NULL UNIQUE, " +
            	    "  stock INTEGER NOT NULL CHECK(stock >= 0), " +
            	    "  price_cents INTEGER NOT NULL CHECK(price_cents >= 0), " +
            	    "  version INTEGER NOT NULL DEFAULT 0, " +
            	    "  created_at TEXT NOT NULL DEFAULT (datetime('now'))" +
            	    ")"
            	);

            	s.execute(
            	    "CREATE TABLE IF NOT EXISTS sales (" +
            	    "  id INTEGER PRIMARY KEY AUTOINCREMENT, " +
            	    "  product_id INTEGER NOT NULL REFERENCES products(id), " +
            	    "  qty INTEGER NOT NULL CHECK(qty > 0), " +
            	    "  total_cents INTEGER NOT NULL, " +
            	    "  created_at TEXT NOT NULL DEFAULT (datetime('now'))" +
            	    ")"
            	);
        }
        // seed if empty
        try (Connection c = getConnection();
             PreparedStatement count = c.prepareStatement("SELECT COUNT(*) FROM products");
             ResultSet rs = count.executeQuery()) {
            rs.next();
            int cnt = rs.getInt(1);
            if (cnt == 0) {
                log.info("Seeding sample data");
                c.setAutoCommit(false);
                try (PreparedStatement ins = c.prepareStatement(
                        "INSERT INTO products(name,stock,price_cents) VALUES(?,?,?)")) {
                    insert(ins, "Kalem", 100, 1990);
                    insert(ins, "Defter", 50, 4990);
                    insert(ins, "Silgi", 200, 990);
                }
                try (PreparedStatement sale = c.prepareStatement(
                     "INSERT INTO sales(product_id,qty,total_cents) VALUES(?,?,?)")) {
                    sale.setInt(1, 1); sale.setInt(2, 2); sale.setInt(3, 3980); sale.executeUpdate();
                }
                c.commit();
            } else {
                log.info("Existing data found, skipping seed");
            }
        }
    }

    private void insert(PreparedStatement ps, String name, int stock, int priceCents) throws SQLException {
        ps.setString(1, name); ps.setInt(2, stock); ps.setInt(3, priceCents); ps.executeUpdate();
    }
}
