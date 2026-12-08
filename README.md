# StoreManager - Hệ Thống Quản Lý Cửa Hàng Bán Lẻ

Ứng dụng quản lý cửa hàng bán lẻ (tạp hóa / siêu thị mini) xây dựng bằng **Java 17+**, **JavaFX (FXML + CSS)**, **MySQL**, **JDBC thuần**, **Maven** theo kiến trúc **MVC**.

## 1. Cấu trúc dự án

- `database/store_manager.sql` — Script tạo database `store_manager` (9 bảng) và dữ liệu mẫu
- `src/main/java/com/storemanager/`
  - `App.java` — Điểm khởi chạy ứng dụng JavaFX (mở `Login.fxml`)
  - `model/` — Các lớp POJO (`Category`, `Product`, `Employee`, `Customer`, `Supplier`, `ImportOrder`, `ImportOrderDetail`, `Invoice`, `InvoiceDetail`)
  - `dao/` — Truy xuất MySQL bằng JDBC (`PreparedStatement`, transaction cho bán hàng và nhập hàng)
  - `controller/` — Controller cho từng màn hình FXML
  - `util/` — `DatabaseConnection` (Singleton), `Session`, `FormatUtil`, `PDFExporter` (iText 7), `ExcelExporter` (Apache POI)
- `src/main/resources/com/storemanager/`
  - `view/` — Các file giao diện `.fxml`
  - `css/styles.css` — Giao diện sidebar, card, bảng và nút bấm

## 2. Thiết lập MySQL

1. Mở MySQL (MySQL Workbench / phpMyAdmin / MySQL CLI) và chạy file:
   `database/store_manager.sql`
2. Kiểm tra thông tin kết nối mặc định trong `DatabaseConnection.java`:
   - URL: `jdbc:mysql://localhost:3306/store_manager?...`
   - User: `root`
   - Password: `""` (rỗng)
   - Có thể ghi đè bằng biến môi trường `STOREMANAGER_DB_URL`, `STOREMANAGER_DB_USER`, `STOREMANAGER_DB_PASSWORD` hoặc `-Dstoremanager.db.password=...`.

## 3. Tài khoản đăng nhập mẫu

- **Admin:** `admin` / `admin`
- **Nhân viên:** `nhanvien` / `123456`

## 4. Chạy ứng dụng

```bash
mvn clean javafx:run
```
