package com.aydin.stoktakip;

import com.aydin.stoktakip.dao.SaleDao;
import com.aydin.stoktakip.db.Db;
import com.aydin.stoktakip.domain.Product;
import com.aydin.stoktakip.domain.Sale;
import com.aydin.stoktakip.service.InventoryService;
import com.aydin.stoktakip.util.CsvExporter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.File;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

public class CliApp {
    private static final Logger log = LoggerFactory.getLogger(CliApp.class);

    public static void main(String[] args) {
        String url = "jdbc:sqlite:inventory.db";
        Db db = new Db(url);
        try {
            db.initAndSeed();
        } catch (Exception e) {
            log.error("DB init failed", e);
            return;
        }

        InventoryService svc = new InventoryService(() -> {
            try { return db.getConnection(); } catch (Exception e) { throw new RuntimeException(e); }
        });

        if (args.length > 0) {
            handleArgsMode(args, svc, db);
        } else {
            runMenuLoop(svc, db);
        }
    }

    private static void handleArgsMode(String[] args, InventoryService svc, Db db) {
        try {
            switch (args[0]) {
                case "add": {
                    String name = getArg(args, "--name");
                    int stock = Integer.parseInt(getArg(args, "--stock", "0"));
                    int priceCents = priceToCents(getArg(args, "--price"));
                    Product p = svc.add(name, stock, priceCents);
                    log.info("Added via args id={} name={}", p.getId(), p.getName());
                    System.out.println("Eklendi: id=" + p.getId() + " name=" + p.getName());
                    break;
                }
                case "list": {
                    List<Product> list = svc.list();
                    for (Product p : list) {
                        String line = String.format("%d | %s | stock=%d | price=%.2f",
                                p.getId(), p.getName(), p.getStock(), p.getPriceCents()/100.0);
                        System.out.println(line);
                        log.info("LIST {}", line);
                    }
                    break;
                }
                case "get": {
                    Optional<String> idStr = optArg(args, "--id");
                    Optional<String> nameStr = optArg(args, "--name");
                    Optional<Product> p = idStr.isPresent()
                            ? svc.getById(Integer.parseInt(idStr.get()))
                            : nameStr.flatMap(n -> {
                                try (Connection c = db.getConnection()) {
                                    return new com.aydin.stoktakip.dao.ProductDao().findByName(c, n);
                                } catch (Exception e) {
                                    throw new RuntimeException(e);
                                }
                            });
                    if (p.isPresent()) {
                        String line = String.format("%d | %s | stock=%d | price_cents=%.2f",
                                p.get().getId(), p.get().getName(), p.get().getStock(), p.get().getPriceCents()/100.0);
                        System.out.println(line);
                        log.info("GET {}", line);
                    } else {
                        System.out.println("Bulunamadı");
                        log.warn("GET not found");
                    }
                    break;
                }
                case "sell": {
                    int id = Integer.parseInt(getArg(args, "--id"));
                    int qty = Integer.parseInt(getArg(args, "--qty"));
                    svc.sell(id, qty);
                    log.info("SELL id={} qty={}", id, qty);
                    System.out.println("Satış ok: id=" + id + " qty=" + qty);
                    break;
                }
                case "restock": {
                    int id = Integer.parseInt(getArg(args, "--id"));
                    int qty = Integer.parseInt(getArg(args, "--qty"));
                    svc.restock(id, qty);
                    log.info("RESTOCK id={} qty={}", id, qty);
                    System.out.println("Stok artırıldı: id=" + id + " +" + qty);
                    break;
                }
                case "export-stocks": {
                    String path = getArg(args, "--file", "stocks.csv");
                    CsvExporter exporter = new CsvExporter();
                    exporter.exportStocks(svc.list(), new File(path));
                    log.info("Exported stocks to {}", path);
                    System.out.println("Stocks CSV: " + path);
                    break;
                }
                case "export-sales": {
                    String path = getArg(args, "--file", "sales.csv");
                    CsvExporter exporter = new CsvExporter();
                    try (Connection c = db.getConnection()) {
                        List<Sale> sales = new SaleDao().findAll(c);
                        exporter.exportSales(sales, new File(path));
                    }
                    log.info("Exported sales to {}", path);
                    System.out.println("Sales CSV: " + path);
                    break;
                }
                default:
                    printHelp();
            }
        } catch (Exception e) {
            log.error("Args mode error", e);
            System.out.println("Hata: " + e.getMessage());
        }
    }

    private static void runMenuLoop(InventoryService svc, Db db) {
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            printMenu();
            int choice;
            try {
                choice = Integer.parseInt(scanner.nextLine());
            } catch (Exception ex) {
                System.out.println("Geçersiz seçim");
                continue;
            }

            try {
                switch (choice) {
                    case 1: addProduct(scanner, svc); break;
                    case 2: listProducts(svc); break;
                    case 3: getProduct(scanner, svc); break;
                    case 4: doSell(scanner, svc); break;
                    case 5: doRestock(scanner, svc); break;
                    case 6: exportStocks(scanner, svc); break;
                    case 7: exportSales(scanner, db); break;
                    case 8:
                        running = false;
                        System.out.println("Çıkılıyor...");
                        log.info("Exiting by user");
                        break;
                    default:
                        System.out.println("Geçersiz seçim");
                }
            } catch (Exception e) {
                log.error("Menu action error", e);
                System.out.println("Hata: " + e.getMessage());
            }
        }
    }

    private static void printMenu() {
        System.out.println(
            "========= Stok Takip =========\n" +
            "1) Ürün Ekle\n" +
            "2) Ürünleri Listele\n" +
            "3) Ürün Sorgula (ID/İsim)\n" +
            "4) Satış Yap\n" +
            "5) Stok Artır\n" +
            "6) Stok Raporu Export Al (CSV)\n" +
            "7) Satış Raporu Export Al (CSV)\n" +
            "8) Çıkış\n" +
            "Seçiminiz: "
        );
    }

    private static void addProduct(Scanner sc, InventoryService svc) throws Exception {
        System.out.print("Ürün adı: ");
        String name = sc.nextLine();
        System.out.print("Başlangıç stok: ");
        int stock = Integer.parseInt(sc.nextLine());
        System.out.print("Fiyat (örn 19.90): ");
        int priceCents = priceToCents(sc.nextLine());
        Product p = svc.add(name, stock, priceCents);
        System.out.println("Eklendi: id=" + p.getId() + " " + p.getName());
    }

    private static void listProducts(InventoryService svc) throws Exception {
        List<Product> list = svc.list();
        System.out.println("ID | İSİM | STOK | FİYAT");
        for (Product p : list) {
            System.out.printf("%d | %s | %d | %.2f%n", p.getId(), p.getName(), p.getStock(), p.getPriceCents()/100.0);
        }
    }

    private static void getProduct(Scanner sc, InventoryService svc) throws Exception {
        System.out.print("ID ya da isim girin (boş geçerseniz iptal): ");
        String input = sc.nextLine().trim();
        if (input.isEmpty()) return;
        Optional<Product> p = input.matches("\\d+")
                ? svc.getById(Integer.parseInt(input))
                : svc.getByName(input);
        System.out.println(p.map(x -> String.format("%d | %s | stock=%d | price_cents=%.2f",
                x.getId(), x.getName(), x.getStock(), x.getPriceCents()/100.0)).orElse("Bulunamadı"));
    }

    private static void doSell(Scanner sc, InventoryService svc) throws Exception {
        System.out.print("Ürün ID: ");
        int id = Integer.parseInt(sc.nextLine());
        System.out.print("Adet: ");
        int qty = Integer.parseInt(sc.nextLine());
        svc.sell(id, qty);
        System.out.println("Satış ok.");
    }

    private static void doRestock(Scanner sc, InventoryService svc) throws Exception {
        System.out.print("Ürün ID: ");
        int id = Integer.parseInt(sc.nextLine());
        System.out.print("Adet: ");
        int qty = Integer.parseInt(sc.nextLine());
        svc.restock(id, qty);
        System.out.println("Stok artırıldı.");
    }

    private static void exportStocks(Scanner sc, InventoryService svc) throws Exception {
        System.out.print("Dosya adı (boşsa stocks.csv): ");
        String path = sc.nextLine().trim();
        if (path.isEmpty()) path = "stocks.csv";
        new CsvExporter().exportStocks(svc.list(), new File(path));
        System.out.println("Stok raporu (CSV) yazıldı: " + path);
    }

    private static void exportSales(Scanner sc, Db db) throws Exception {
        System.out.print("Dosya adı (boşsa sales.csv): ");
        String path = sc.nextLine().trim();
        if (path.isEmpty()) path = "sales.csv";
        try (Connection c = db.getConnection()) {
            List<Sale> sales = new SaleDao().findAll(c);
            new CsvExporter().exportSales(sales, new File(path));
        }
        System.out.println("Satış raporu (CSV) yazıldı: " + path);
    }
    
    private static String getArg(String[] args, String key) { return getArg(args, key, null); }
    private static String getArg(String[] args, String key, String def) {
        for (int i=0; i<args.length-1; i++) if (args[i].equals(key)) return args[i+1];
        if (def != null) return def;
        throw new IllegalArgumentException("Eksik argüman: " + key);
    }
    private static Optional<String> optArg(String[] args, String key) {
        for (int i=0; i<args.length-1; i++) if (args[i].equals(key)) return Optional.of(args[i+1]);
        return Optional.empty();
    }
    private static int priceToCents(String s) {
        double d = Double.parseDouble(s.replace(',','.'));
        return (int)Math.round(d*100.0);
    }

    private static void printHelp() {
        System.out.println("Kullanım:\n" +
                "add --name <isim> --stock <adet> --price <fiyat>\n" +
                "list\n" +
                "get --id <id> | --name <isim>\n" +
                "sell --id <id> --qty <adet>\n" +
                "restock --id <id> --qty <adet>\n" +
                "export-stocks [--file <dosya>]\n" +
                "export-sales [--file <dosya>]");
    }
}
