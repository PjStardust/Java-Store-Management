-- ============================================================================
-- StoreManager Database Schema & Sample Data
-- MySQL 8.0+
-- ============================================================================

DROP DATABASE IF EXISTS store_manager;
CREATE DATABASE store_manager
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE store_manager;

-- 1. Categories
CREATE TABLE categories (
    category_id INT AUTO_INCREMENT PRIMARY KEY,
    category_name VARCHAR(100) NOT NULL UNIQUE,
    description TEXT
) ENGINE=InnoDB;

-- 2. Products
CREATE TABLE products (
    product_id INT AUTO_INCREMENT PRIMARY KEY,
    product_name VARCHAR(150) NOT NULL,
    category_id INT NOT NULL,
    price DECIMAL(15, 2) NOT NULL CHECK (price >= 0),
    stock_quantity INT NOT NULL DEFAULT 0 CHECK (stock_quantity >= 0),
    description TEXT,
    CONSTRAINT fk_products_category
        FOREIGN KEY (category_id) REFERENCES categories(category_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
) ENGINE=InnoDB;

-- 3. Employees
CREATE TABLE employees (
    employee_id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    phone VARCHAR(20),
    email VARCHAR(100),
    role ENUM('ADMIN', 'EMPLOYEE') NOT NULL DEFAULT 'EMPLOYEE',
    is_active BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

-- 4. Customers
CREATE TABLE customers (
    customer_id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    phone VARCHAR(20),
    email VARCHAR(100),
    address VARCHAR(255),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 5. Suppliers
CREATE TABLE suppliers (
    supplier_id INT AUTO_INCREMENT PRIMARY KEY,
    supplier_name VARCHAR(150) NOT NULL,
    phone VARCHAR(20),
    email VARCHAR(100),
    address VARCHAR(255)
) ENGINE=InnoDB;

-- 6. Import Orders
CREATE TABLE import_orders (
    import_id INT AUTO_INCREMENT PRIMARY KEY,
    supplier_id INT NOT NULL,
    employee_id INT NOT NULL,
    total_amount DECIMAL(15, 2) NOT NULL DEFAULT 0,
    import_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    note TEXT,
    CONSTRAINT fk_import_orders_supplier
        FOREIGN KEY (supplier_id) REFERENCES suppliers(supplier_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    CONSTRAINT fk_import_orders_employee
        FOREIGN KEY (employee_id) REFERENCES employees(employee_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
) ENGINE=InnoDB;

-- 7. Import Order Details
CREATE TABLE import_order_details (
    detail_id INT AUTO_INCREMENT PRIMARY KEY,
    import_id INT NOT NULL,
    product_id INT NOT NULL,
    quantity INT NOT NULL CHECK (quantity > 0),
    unit_price DECIMAL(15, 2) NOT NULL CHECK (unit_price >= 0),
    CONSTRAINT fk_import_details_order
        FOREIGN KEY (import_id) REFERENCES import_orders(import_id)
        ON UPDATE CASCADE
        ON DELETE CASCADE,
    CONSTRAINT fk_import_details_product
        FOREIGN KEY (product_id) REFERENCES products(product_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
) ENGINE=InnoDB;

-- 8. Invoices
CREATE TABLE invoices (
    invoice_id INT AUTO_INCREMENT PRIMARY KEY,
    customer_id INT NULL,
    employee_id INT NOT NULL,
    total_amount DECIMAL(15, 2) NOT NULL DEFAULT 0,
    payment_method ENUM('CASH', 'TRANSFER') NOT NULL DEFAULT 'CASH',
    invoice_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    note TEXT,
    CONSTRAINT fk_invoices_customer
        FOREIGN KEY (customer_id) REFERENCES customers(customer_id)
        ON UPDATE CASCADE
        ON DELETE SET NULL,
    CONSTRAINT fk_invoices_employee
        FOREIGN KEY (employee_id) REFERENCES employees(employee_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
) ENGINE=InnoDB;

-- 9. Invoice Details
CREATE TABLE invoice_details (
    detail_id INT AUTO_INCREMENT PRIMARY KEY,
    invoice_id INT NOT NULL,
    product_id INT NOT NULL,
    quantity INT NOT NULL CHECK (quantity > 0),
    unit_price DECIMAL(15, 2) NOT NULL CHECK (unit_price >= 0),
    CONSTRAINT fk_invoice_details_invoice
        FOREIGN KEY (invoice_id) REFERENCES invoices(invoice_id)
        ON UPDATE CASCADE
        ON DELETE CASCADE,
    CONSTRAINT fk_invoice_details_product
        FOREIGN KEY (product_id) REFERENCES products(product_id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
) ENGINE=InnoDB;

-- ============================================================================
-- SAMPLE DATA
-- ============================================================================

-- Employees: 1 Admin (admin/admin), 1 Employee (nhanvien/123456)
INSERT INTO employees (full_name, username, password, phone, email, role, is_active) VALUES
('Quản trị viên', 'admin', 'admin', '0901234567', 'admin@storemanager.vn', 'ADMIN', TRUE),
('Nguyễn Văn An', 'nhanvien', '123456', '0912345678', 'an.nv@storemanager.vn', 'EMPLOYEE', TRUE);

-- Categories: 5 categories
INSERT INTO categories (category_name, description) VALUES
('Đồ uống', 'Nước giải khát, nước suối, trà đóng chai, cà phê lon'),
('Bánh kẹo', 'Bánh quy, snack, kẹo các loại'),
('Thực phẩm khô', 'Mì ăn liền, gạo, gia vị, đồ hộp'),
('Sữa & Chế phẩm', 'Sữa tươi, sữa chua, phô mai'),
('Hóa mỹ phẩm', 'Dầu gội, sữa tắm, nước rửa chén, bột giặt');

-- Products: 15 sample products
INSERT INTO products (product_name, category_id, price, stock_quantity, description) VALUES
('Nước ngọt Coca-Cola 330ml', 1, 10000, 120, 'Lon 330ml ướp lạnh'),
('Nước suối Aquafina 500ml', 1, 5000, 200, 'Chai 500ml tinh khiết'),
('Trà xanh Không Độ 455ml', 1, 12000, 85, 'Trà xanh vị chanh'),
('Snack khoai tây Lay''s 95g', 2, 22000, 45, 'Vị tự nhiên gói lớn'),
('Bánh quy Oreo 133g', 2, 18000, 60, 'Bánh quy sô-cô-la nhân kem vani'),
('Kẹo dẻo Haribo 80g', 2, 25000, 8, 'Kẹo dẻo hình gấu nhiều vị'),
('Mì Hảo Hảo Tôm Chua Cay', 3, 4500, 300, 'Gói 75g tiện lợi'),
('Gạo ST25 Túi 5kg', 3, 165000, 25, 'Gạo thơm đặc sản Sóc Trăng'),
('Nước mắm Nam Ngư 750ml', 3, 42000, 40, 'Chai thủy tinh/nhựa 750ml'),
('Dầu ăn Tường An 1L', 3, 55000, 6, 'Dầu thực vật tinh luyện 1 lít'),
('Sữa tươi Vinamilk 100% 1L', 4, 34000, 50, 'Hộp 1 lít ít đường'),
('Lốc 4 hộp sữa chua Vinamilk', 4, 28000, 35, 'Sữa chua có đường 4x100g'),
('Dầu gội Clear Bạc Hà 630g', 5, 175000, 18, 'Chai 630g sạch gàu mát lạnh'),
('Nước rửa chén Sunlight 750g', 5, 32000, 5, 'Hương chanh khử mùi tanh'),
('Bột giặt OMO Matic 3.6kg', 5, 195000, 15, 'Túi lớn dành cho máy giặt cửa trên');

-- Sample Customers
INSERT INTO customers (full_name, phone, email, address) VALUES
('Trần Thị Bình', '0987654321', 'binh.tran@gmail.com', '123 Lê Lợi, Q.1, TP.HCM'),
('Lê Hoàng Minh', '0976543210', 'minh.le@gmail.com', '45 Nguyễn Huệ, Q.1, TP.HCM'),
('Phạm Thu Hương', '0965432109', 'huong.pham@gmail.com', '89 Hai Bà Trưng, Q.3, TP.HCM');

-- Sample Suppliers
INSERT INTO suppliers (supplier_name, phone, email, address) VALUES
('Công ty TNHH Phân phối Hàng Tiêu Dùng Sài Gòn', '02838123456', 'contact@saigonfmcg.vn', 'KCN Tân Bình, TP.HCM'),
('Nhà phân phối Thực phẩm & Đồ uống Miền Nam', '02839654321', 'sales@miennamfood.vn', 'Q. Bình Tân, TP.HCM'),
('Công ty Cổ phần Sữa & Dinh Dưỡng Việt', '02837112233', 'info@suaviet.vn', 'Q.7, TP.HCM');
