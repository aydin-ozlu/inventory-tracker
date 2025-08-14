# CLI Tabanlı Stok Takip Sistemi

Bu proje, komut satırı üzerinden çalışan bir stok takip sistemidir. SQLite veritabanı kullanır ve ürünler ile stok bilgilerini yönetir. Satış işlemleri, stok sorgulama, ürün ekleme ve CSV raporlama işlemleri desteklenir.

## Özellikler

- Ürün ekleme
- Ürün listesi görüntüleme
- Ürün sorgulama (ID veya isim)
- Satış işlemi
- Stok artırma
- CSV formatında stok ve satış raporları
- Concurrency kontrolü ile stok tutarlılığı
- SLF4J + Logback ile loglama
- Test edilebilirlik ve sürdürülebilirlik

## Teknolojiler

- Java 17+
- SQLite + JDBC
- SLF4J + Logback
- Maven
- JUnit 5

## Kurulum

1. Projeyi klonlayın:

```bash
git clone https://github.com/aydin-ozlu/inventory-tracker
cd stoktakip
```

2. Maven ile derleyin:

```bash
mvn clean package
```

3. Uygulamayı çalıştırın:

```bash
java -jar target/stoktakip-1.0.0.jar
```

## Kullanım

### Menü Modu

Program başlatıldığında menü ekranı gelir:

```
1) Ürün Ekle
2) Ürünleri Listele
3) Ürün Sorgula (ID/İsim)
4) Satış Yap
5) Stok Artır
6) Stok Raporu Export Al (CSV)
7) Satış Raporu Export Al (CSV)
8) Çıkış
Seçiminiz:
```

### Parametre Modu

Programı parametre ile de çalıştırabilirsiniz:

```bash
java -jar target/stoktakip-1.0.0.jar add --name "Mavi Kalem" --stock 10 --price 12.50
java -jar target/stoktakip-1.0.0.jar list
java -jar target/stoktakip-1.0.0.jar sell --id 1 --qty 2
java -jar target/stoktakip-1.0.0.jar restock --id 1 --qty 5
java -jar target/stoktakip-1.0.0.jar export-stocks --file stocks.csv
java -jar target/stoktakip-1.0.0.jar export-sales --file sales.csv
```

## Testler

- mvn test
- Concurrency testleri `InventoryServiceConcurrentTest` ile yapılmıştır.
- CSV export testleri geçici dosya üzerinde çalışır.


## Dikkat Edilmesi Gerekenler

- SQLite UNIQUE constraint nedeniyle ürün isimleri benzersiz olmalıdır.
- Concurrency sırasında `ReentrantLock` ile stok tutarlılığı sağlanır.
- Hatalar SLF4J logları ile kaydedilir.

