package com.aydin.stoktakip.service;

import com.aydin.stoktakip.dao.ProductDao;
import com.aydin.stoktakip.dao.SaleDao;
import com.aydin.stoktakip.domain.Product;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.locks.ReentrantLock;

public class InventoryService {
    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final java.util.function.Supplier<Connection> connectionSupplier;
    private final ProductDao productDao = new ProductDao();
    private final SaleDao saleDao = new SaleDao();
    private final ConcurrentMap<Integer, ReentrantLock> locks = new ConcurrentHashMap<>();

    public InventoryService(java.util.function.Supplier<Connection> connectionSupplier) {
        this.connectionSupplier = connectionSupplier;
    }

    private ReentrantLock lockFor(int productId) {
        return locks.computeIfAbsent(productId, k -> new ReentrantLock());
    }

    public Product add(String name, int stock, int priceCents) throws SQLException {
        try (Connection c = connectionSupplier.get()) {
            c.setAutoCommit(false); // transaction başlat
            Product p = productDao.insert(c, name.trim(), Math.max(0, stock), Math.max(0, priceCents));
            c.commit();
            log.info("Added product id={} name={} stock={} price_cents={}", 
                     p.getId(), p.getName(), p.getStock(), p.getPriceCents());
            return p;
        } catch (SQLException e) {
            log.error("Add failed name={}", name, e);
            throw e;
        }
    }

    public List<Product> list() throws SQLException {
        try (Connection c = connectionSupplier.get()) {
            List<Product> list = productDao.findAll(c);
            log.info("List products count={}", list.size());
            return list;
        }
    }

    public Optional<Product> getById(int id) throws SQLException {
        try (Connection c = connectionSupplier.get()) {
            Optional<Product> p = productDao.findById(c, id);
            log.info("Get product id={} found={}", id, p.isPresent());
            return p;
        }
    }

    public Optional<Product> getByName(String name) throws SQLException {
        try (Connection c = connectionSupplier.get()) {
            Optional<Product> p = productDao.findByName(c, name);
            log.info("Get product name={} found={}", name, p.isPresent());
            return p;
        }
    }

    public void restock(int productId, int qty) throws SQLException {
        if (qty <= 0) throw new IllegalArgumentException("qty > 0 olmalı");
        changeStock(productId, qty, false);
    }

    public void sell(int productId, int qty) throws SQLException {
        if (qty <= 0) throw new IllegalArgumentException("qty > 0 olmalı");
        changeStock(productId, -qty, true);
    }

    private void changeStock(int productId, int delta, boolean isSale) throws SQLException {
        ReentrantLock lock = lockFor(productId);
        lock.lock();
        try (Connection c = connectionSupplier.get()) {
            c.setAutoCommit(false); // transaction başlat
            Product p = productDao.findById(c, productId)
                    .orElseThrow(() -> new IllegalArgumentException("Ürün bulunamadı: " + productId));

            int newStock = p.getStock() + delta;
            if (newStock < 0) {
                c.rollback();
                log.warn("Insufficient stock pid={} stock={} delta={}", productId, p.getStock(), delta);
                throw new IllegalStateException("Yetersiz stok");
            }

            boolean ok = productDao.updateStockOptimistic(c, productId, newStock, p.getVersion());
            if (!ok) {
                c.rollback();
                log.warn("Optimistic lock failed pid={} expectedVersion={}", productId, p.getVersion());
                throw new ConcurrentModificationException("Stok başka işlem tarafından değişti, tekrar deneyin");
            }

            if (isSale) {
                int qty = -delta;
                int total_cents = p.getPriceCents() * qty;
                saleDao.insert(c, productId, qty, total_cents);
                log.info("Sale recorded pid={} qty={} total_cents={}", productId, qty, total_cents);
            }

            c.commit();
            log.info("Stock changed pid={} delta={} newStock={}", productId, delta, newStock);
        } catch (SQLException e) {
            log.error("changeStock failed pid={} delta={}", productId, delta, e);
            throw e;
        } finally {
            lock.unlock();
        }
    }
}
