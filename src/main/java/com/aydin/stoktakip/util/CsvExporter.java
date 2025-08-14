package com.aydin.stoktakip.util;

import com.aydin.stoktakip.domain.Product;
import com.aydin.stoktakip.domain.Sale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class CsvExporter {
    private static final Logger log = LoggerFactory.getLogger(CsvExporter.class);

    public void exportStocks(List<Product> products, File file) throws IOException {
        try (Writer w = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            w.write("id,name,stock,price_cents\n");
            for (Product p : products) {
                w.write(p.getId() + "," + csv(p.getName()) + "," + p.getStock() + "," + p.getPriceCents() + "\n");
            }
            log.info("Stocks exported to {}", file.getAbsolutePath());
        }
    }

    public void exportSales(List<Sale> sales, File file) throws IOException {
        try (Writer w = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            w.write("id,product_id,qty,total,created_at\n");
            for (Sale s : sales) {
                w.write(s.getId() + "," + s.getProductId() + "," + s.getQty() + "," + s.getTotal() + "," + csv(s.getCreatedAt()) + "\n");
            }
            log.info("Sales exported to {}", file.getAbsolutePath());
        }
    }

    private static String csv(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"")) return "\"" + s.replace("\"", "\"\"") + "\"";
        return s;
    }
}
