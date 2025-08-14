package com.aydin.stoktakip;

import com.aydin.stoktakip.db.Db;
import com.aydin.stoktakip.domain.Product;
import com.aydin.stoktakip.domain.Sale;
import com.aydin.stoktakip.service.InventoryService;
import com.aydin.stoktakip.util.CsvExporter;
import org.junit.jupiter.api.*;
import java.io.File;
import java.nio.file.Files;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class InventoryServiceConcurrentTest {

    private InventoryService svc;
    private Db db;

    @BeforeAll
    void setup() throws Exception {
        File tempDb = Files.createTempFile("testdb", ".db").toFile();
        tempDb.deleteOnExit();

        db = new Db("jdbc:sqlite:" + tempDb.getAbsolutePath());
        db.initAndSeed();

        svc = new InventoryService(() -> {
            try {
                return db.getConnection();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    @Test
    void concurrentSellDoesNotGoNegative() throws Exception {
        Product p = svc.add("KalemTest", 5, 1000);

        Runnable sell3 = () -> { try { svc.sell(p.getId(), 3); } catch (Exception ignored) {} };
        Runnable sell3b = () -> { try { svc.sell(p.getId(), 3); } catch (Exception ignored) {} };

        Thread t1 = new Thread(sell3); Thread t2 = new Thread(sell3b);
        t1.start(); t2.start(); t1.join(); t2.join();

        Product after = svc.getById(p.getId()).orElseThrow();
        assertTrue(after.getStock() >= 0);
    }

    @Test
    void restockIncreasesStock() throws Exception {
        Product p = svc.add("TahtaTest", 2, 50000);
        svc.restock(p.getId(), 5);
        Product after = svc.getById(p.getId()).orElseThrow();
        assertEquals(7, after.getStock());
    }

    @Test
    void saleRecordsCorrectTotal() throws Exception {
        Product p = svc.add("SilgiTest", 10, 500);
        svc.sell(p.getId(), 3);

        try (Connection c = db.getConnection()) {
            List<Sale> sales = new com.aydin.stoktakip.dao.SaleDao().findAll(c);
            Optional<Sale> s = sales.stream().filter(x -> x.getProductId() == p.getId()).findFirst();
            assertTrue(s.isPresent());
            assertEquals(3 * 500, s.get().getTotal());
        }
    }

    @Test
    void optimisticLockPreventsConflict() throws Exception {
        Product p = svc.add("CetvelTest", 5, 1500);

        // simulate concurrent updates
        ExecutorService ex = Executors.newFixedThreadPool(2);
        Callable<Boolean> t1 = () -> {
            svc.restock(p.getId(), 2);
            return true;
        };
        Callable<Boolean> t2 = () -> {
            svc.restock(p.getId(), 3);
            return true;
        };

        List<Future<Boolean>> results = ex.invokeAll(List.of(t1, t2));
        ex.shutdown();
        ex.awaitTermination(5, TimeUnit.SECONDS);

        Product after = svc.getById(p.getId()).orElseThrow();
        assertEquals(10, after.getStock()); // 5+2+3
    }

    @Test
    void csvExportWorks() throws Exception {
        Product p1 = svc.add("KitapTest", 3, 2500);
        svc.sell(p1.getId(), 2);

        File stockFile = File.createTempFile("stocks", ".csv");
        File salesFile = File.createTempFile("sales", ".csv");

        CsvExporter exporter = new CsvExporter();
        exporter.exportStocks(svc.list(), stockFile);
        try (Connection c = db.getConnection()) {
            List<Sale> sales = new com.aydin.stoktakip.dao.SaleDao().findAll(c);
            exporter.exportSales(sales, salesFile);
        }

        assertTrue(Files.size(stockFile.toPath()) > 0);
        assertTrue(Files.size(salesFile.toPath()) > 0);

        stockFile.deleteOnExit();
        salesFile.deleteOnExit();
    }
}
