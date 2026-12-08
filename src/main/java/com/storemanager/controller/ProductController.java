package com.storemanager.controller;

import com.storemanager.dao.CategoryDAO;
import com.storemanager.dao.ProductDAO;
import com.storemanager.model.Category;
import com.storemanager.model.Product;
import com.storemanager.util.FormatUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.List;
import java.util.Objects;

public class ProductController {

    @FXML
    private TextField txtSearch;

    @FXML
    private ComboBox<Category> cbFilterCategory;

    @FXML
    private TableView<Product> tblProducts;

    @FXML
    private TableColumn<Product, Integer> colId;

    @FXML
    private TableColumn<Product, String> colName;

    @FXML
    private TableColumn<Product, String> colCategory;

    @FXML
    private TableColumn<Product, String> colPrice;

    @FXML
    private TableColumn<Product, Integer> colStock;

    @FXML
    private TableColumn<Product, String> colDescription;

    @FXML
    private Label lblFormTitle;

    @FXML
    private TextField txtName;

    @FXML
    private ComboBox<Category> cbCategory;

    @FXML
    private TextField txtPrice;

    @FXML
    private TextField txtStock;

    @FXML
    private TextArea txtDescription;

    @FXML
    private Button btnAdd;

    @FXML
    private Button btnUpdate;

    @FXML
    private Button btnDelete;

    private final ProductDAO productDAO = new ProductDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();

    private final ObservableList<Product> masterProducts = FXCollections.observableArrayList();
    private FilteredList<Product> filteredProducts;
    private Product selectedProduct;

    private static final Category ALL_CATEGORIES = new Category(0, "Tất cả danh mục", "");

    @FXML
    public void initialize() {
        setupTable();
        loadCategories();
        loadProducts();
        setupFilterListeners();
        updateFormMode(null);
    }

    private void setupTable() {
        colId.setCellValueFactory(new PropertyValueFactory<>("productId"));
        colName.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colCategory.setCellValueFactory(new PropertyValueFactory<>("categoryName"));
        colPrice.setCellValueFactory(cell ->
                new SimpleStringProperty(FormatUtil.formatCurrency(cell.getValue().getPrice())));
        colStock.setCellValueFactory(new PropertyValueFactory<>("stockQuantity"));
        colDescription.setCellValueFactory(new PropertyValueFactory<>("description"));

        filteredProducts = new FilteredList<>(masterProducts, p -> true);
        tblProducts.setItems(filteredProducts);

        tblProducts.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                populateForm(newVal);
            }
        });
    }

    private void setupFilterListeners() {
        txtSearch.textProperty().addListener((obs, oldVal, newVal) -> applyFilter());
        cbFilterCategory.valueProperty().addListener((obs, oldVal, newVal) -> applyFilter());
    }

    private void applyFilter() {
        String keyword = txtSearch.getText() == null ? "" : txtSearch.getText().trim().toLowerCase();
        Category filterCat = cbFilterCategory.getValue();
        int filterCatId = filterCat == null ? 0 : filterCat.getCategoryId();

        filteredProducts.setPredicate(product -> {
            boolean matchesName = keyword.isEmpty()
                    || (product.getProductName() != null && product.getProductName().toLowerCase().contains(keyword));
            boolean matchesCategory = filterCatId == 0 || product.getCategoryId() == filterCatId;
            return matchesName && matchesCategory;
        });
    }

    private void loadCategories() {
        try {
            List<Category> categories = categoryDAO.getAll();
            cbCategory.setItems(FXCollections.observableArrayList(categories));

            ObservableList<Category> filterList = FXCollections.observableArrayList();
            filterList.add(ALL_CATEGORIES);
            filterList.addAll(categories);
            cbFilterCategory.setItems(filterList);
            cbFilterCategory.getSelectionModel().selectFirst();
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi tải danh mục", e.getMessage());
        }
    }

    private void loadProducts() {
        try {
            masterProducts.setAll(productDAO.getAll());
            applyFilter();
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi tải danh sách sản phẩm", e.getMessage());
        }
    }

    private void populateForm(Product product) {
        updateFormMode(product);
        txtName.setText(product.getProductName());
        txtPrice.setText(product.getPrice() != null ? product.getPrice().stripTrailingZeros().toPlainString() : "0");
        txtStock.setText(String.valueOf(product.getStockQuantity()));
        txtDescription.setText(product.getDescription() != null ? product.getDescription() : "");

        for (Category cat : cbCategory.getItems()) {
            if (cat.getCategoryId() == product.getCategoryId()) {
                cbCategory.setValue(cat);
                break;
            }
        }
    }

    private void updateFormMode(Product product) {
        this.selectedProduct = product;
        boolean editing = product != null;
        lblFormTitle.setText(editing
                ? "Thông tin sản phẩm (Đang sửa mã #" + product.getProductId() + ")"
                : "Thông tin sản phẩm (Thêm mới)");
        btnAdd.setDisable(editing);
        btnUpdate.setDisable(!editing);
        btnDelete.setDisable(!editing);
    }

    @FXML
    private void handleNewProduct() {
        tblProducts.getSelectionModel().clearSelection();
        txtName.clear();
        cbCategory.getSelectionModel().clearSelection();
        txtPrice.clear();
        txtStock.clear();
        txtDescription.clear();
        updateFormMode(null);
        txtName.requestFocus();
    }

    @FXML
    private void handleAdd() {
        Product product = buildProductFromForm();
        if (product == null) {
            return;
        }
        try {
            productDAO.insert(product);
            FormatUtil.showInfo("Thành công", "Đã thêm sản phẩm \"" + product.getProductName() + "\".");
            loadProducts();
            handleNewProduct();
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi thêm sản phẩm", e.getMessage());
        }
    }

    @FXML
    private void handleUpdate() {
        if (selectedProduct == null) {
            FormatUtil.showWarning("Chưa chọn sản phẩm", "Vui lòng chọn một sản phẩm trong bảng để cập nhật.");
            return;
        }
        Product product = buildProductFromForm();
        if (product == null) {
            return;
        }
        product.setProductId(selectedProduct.getProductId());

        try {
            if (productDAO.update(product)) {
                FormatUtil.showInfo("Thành công", "Đã cập nhật sản phẩm.");
                loadProducts();
                handleNewProduct();
            } else {
                FormatUtil.showError("Thất bại", "Không tìm thấy sản phẩm cần cập nhật.");
            }
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi cập nhật sản phẩm", e.getMessage());
        }
    }

    @FXML
    private void handleDelete() {
        if (selectedProduct == null) {
            FormatUtil.showWarning("Chưa chọn sản phẩm", "Vui lòng chọn sản phẩm cần xóa.");
            return;
        }
        if (!FormatUtil.showConfirm("Xác nhận xóa",
                "Bạn có chắc chắn muốn xóa sản phẩm \"" + selectedProduct.getProductName() + "\"?")) {
            return;
        }

        try {
            if (productDAO.isProductReferenced(selectedProduct.getProductId())) {
                FormatUtil.showError("Không thể xóa",
                        "Sản phẩm này đã phát sinh hóa đơn bán hoặc phiếu nhập hàng nên không thể xóa.");
                return;
            }
            if (productDAO.delete(selectedProduct.getProductId())) {
                FormatUtil.showInfo("Thành công", "Đã xóa sản phẩm.");
                loadProducts();
                handleNewProduct();
            }
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi xóa sản phẩm", "Không thể xóa sản phẩm: " + e.getMessage());
        }
    }

    private Product buildProductFromForm() {
        String name = txtName.getText() == null ? "" : txtName.getText().trim();
        Category category = cbCategory.getValue();
        String priceText = txtPrice.getText() == null ? "" : txtPrice.getText().trim();
        String stockText = txtStock.getText() == null ? "" : txtStock.getText().trim();
        String description = txtDescription.getText() == null ? "" : txtDescription.getText().trim();

        if (name.isEmpty()) {
            FormatUtil.showWarning("Dữ liệu không hợp lệ", "Tên sản phẩm không được để trống.");
            txtName.requestFocus();
            return null;
        }
        if (category == null) {
            FormatUtil.showWarning("Dữ liệu không hợp lệ", "Vui lòng chọn danh mục sản phẩm.");
            cbCategory.requestFocus();
            return null;
        }

        BigDecimal price;
        try {
            price = FormatUtil.parseCurrency(priceText);
            if (price.compareTo(BigDecimal.ZERO) <= 0) {
                FormatUtil.showWarning("Dữ liệu không hợp lệ", "Giá bán phải lớn hơn 0.");
                txtPrice.requestFocus();
                return null;
            }
        } catch (NumberFormatException e) {
            FormatUtil.showWarning("Dữ liệu không hợp lệ", "Giá bán phải là số hợp lệ.");
            txtPrice.requestFocus();
            return null;
        }

        int stock;
        try {
            stock = Integer.parseInt(stockText);
            if (stock < 0) {
                FormatUtil.showWarning("Dữ liệu không hợp lệ", "Số lượng tồn kho phải >= 0.");
                txtStock.requestFocus();
                return null;
            }
        } catch (NumberFormatException e) {
            FormatUtil.showWarning("Dữ liệu không hợp lệ", "Số lượng tồn kho phải là số nguyên.");
            txtStock.requestFocus();
            return null;
        }

        Product p = new Product();
        p.setProductName(name);
        p.setCategoryId(category.getCategoryId());
        p.setCategoryName(category.getCategoryName());
        p.setPrice(price);
        p.setStockQuantity(stock);
        p.setDescription(description);
        return p;
    }

    @FXML
    private void handleOpenCategoryDialog() {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Quản lý Danh mục sản phẩm");

        TableView<Category> tblCat = new TableView<>();
        TableColumn<Category, Integer> colCatId = new TableColumn<>("Mã");
        colCatId.setCellValueFactory(new PropertyValueFactory<>("categoryId"));
        colCatId.setPrefWidth(60);

        TableColumn<Category, String> colCatName = new TableColumn<>("Tên danh mục");
        colCatName.setCellValueFactory(new PropertyValueFactory<>("categoryName"));
        colCatName.setPrefWidth(180);

        TableColumn<Category, String> colCatDesc = new TableColumn<>("Mô tả");
        colCatDesc.setCellValueFactory(new PropertyValueFactory<>("description"));
        colCatDesc.setPrefWidth(260);

        tblCat.getColumns().addAll(colCatId, colCatName, colCatDesc);
        VBox.setVgrow(tblCat, Priority.ALWAYS);

        TextField txtCatName = new TextField();
        txtCatName.setPromptText("Tên danh mục *");
        TextField txtCatDesc = new TextField();
        txtCatDesc.setPromptText("Mô tả danh mục");

        Button btnCatAdd = new Button("Thêm");
        btnCatAdd.getStyleClass().add("btn-success");
        Button btnCatUpdate = new Button("Cập nhật");
        btnCatUpdate.getStyleClass().add("btn-primary");
        btnCatUpdate.setDisable(true);
        Button btnCatDelete = new Button("Xóa");
        btnCatDelete.getStyleClass().add("btn-danger");
        btnCatDelete.setDisable(true);
        Button btnCatClear = new Button("Làm mới");
        btnCatClear.getStyleClass().add("btn-secondary");

        Runnable reloadCategories = () -> {
            try {
                tblCat.setItems(FXCollections.observableArrayList(categoryDAO.getAll()));
            } catch (SQLException e) {
                FormatUtil.showError("Lỗi tải danh mục", e.getMessage());
            }
        };

        Runnable resetForm = () -> {
            tblCat.getSelectionModel().clearSelection();
            txtCatName.clear();
            txtCatDesc.clear();
            btnCatAdd.setDisable(false);
            btnCatUpdate.setDisable(true);
            btnCatDelete.setDisable(true);
        };

        tblCat.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV != null) {
                txtCatName.setText(newV.getCategoryName());
                txtCatDesc.setText(newV.getDescription() != null ? newV.getDescription() : "");
                btnCatAdd.setDisable(true);
                btnCatUpdate.setDisable(false);
                btnCatDelete.setDisable(false);
            }
        });

        btnCatAdd.setOnAction(e -> {
            String name = txtCatName.getText() == null ? "" : txtCatName.getText().trim();
            String desc = txtCatDesc.getText() == null ? "" : txtCatDesc.getText().trim();
            if (name.isEmpty()) {
                FormatUtil.showWarning("Thiếu thông tin", "Tên danh mục không được để trống.");
                return;
            }
            try {
                categoryDAO.insert(new Category(0, name, desc));
                FormatUtil.showInfo("Thành công", "Đã thêm danh mục mới.");
                reloadCategories.run();
                resetForm.run();
            } catch (SQLIntegrityConstraintViolationException ex) {
                FormatUtil.showWarning("Trùng tên danh mục", "Danh mục \"" + name + "\" đã tồn tại.");
            } catch (SQLException ex) {
                FormatUtil.showError("Lỗi thêm danh mục", ex.getMessage());
            }
        });

        btnCatUpdate.setOnAction(e -> {
            Category selected = tblCat.getSelectionModel().getSelectedItem();
            if (selected == null) return;
            String name = txtCatName.getText() == null ? "" : txtCatName.getText().trim();
            String desc = txtCatDesc.getText() == null ? "" : txtCatDesc.getText().trim();
            if (name.isEmpty()) {
                FormatUtil.showWarning("Thiếu thông tin", "Tên danh mục không được để trống.");
                return;
            }
            try {
                selected.setCategoryName(name);
                selected.setDescription(desc);
                categoryDAO.update(selected);
                FormatUtil.showInfo("Thành công", "Đã cập nhật danh mục.");
                reloadCategories.run();
                resetForm.run();
            } catch (SQLIntegrityConstraintViolationException ex) {
                FormatUtil.showWarning("Trùng tên danh mục", "Danh mục \"" + name + "\" đã tồn tại.");
            } catch (SQLException ex) {
                FormatUtil.showError("Lỗi cập nhật danh mục", ex.getMessage());
            }
        });

        btnCatDelete.setOnAction(e -> {
            Category selected = tblCat.getSelectionModel().getSelectedItem();
            if (selected == null) return;
            if (!FormatUtil.showConfirm("Xác nhận xóa",
                    "Xóa danh mục \"" + selected.getCategoryName() + "\"?")) {
                return;
            }
            try {
                if (categoryDAO.hasProducts(selected.getCategoryId())) {
                    FormatUtil.showError("Không thể xóa", "Danh mục đang có sản phẩm, không thể xóa.");
                    return;
                }
                categoryDAO.delete(selected.getCategoryId());
                FormatUtil.showInfo("Thành công", "Đã xóa danh mục.");
                reloadCategories.run();
                resetForm.run();
            } catch (SQLException ex) {
                FormatUtil.showError("Lỗi xóa danh mục", ex.getMessage());
            }
        });

        btnCatClear.setOnAction(e -> resetForm.run());

        HBox actions = new HBox(10, btnCatAdd, btnCatUpdate, btnCatDelete, btnCatClear);
        VBox root = new VBox(12,
                new Label("Danh sách danh mục"),
                tblCat,
                new Label("Tên danh mục *"),
                txtCatName,
                new Label("Mô tả"),
                txtCatDesc,
                actions
        );
        root.setPadding(new Insets(16));

        reloadCategories.run();

        Scene scene = new Scene(root, 560, 480);
        scene.getStylesheets().add(Objects.requireNonNull(
                getClass().getResource("/com/storemanager/css/styles.css")).toExternalForm());
        dialog.setScene(scene);
        dialog.showAndWait();

        loadCategories();
        loadProducts();
    }
}
