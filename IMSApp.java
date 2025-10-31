// IMSApp.java
// Single-file Swing GUI for Product, Supplier, Sale, Sale_Product (SQL Server)
// Compile: javac -cp ".;mssql-jdbc.jar" IMSApp.java
// Run:     java -cp ".;mssql-jdbc.jar" IMSApp

import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class IMSApp {
    // ---------- DB Utility ----------
    public static class DBUtil {
        // Change serverName or databaseName if needed
        private static final String URL = "jdbc:sqlserver://LAPTOP-R0I6F6M9:1433;databaseName=master;integratedSecurity=true;encrypt=false";

        static {
            try {
                System.setProperty("java.library.path", "C:\\Program Files\\mssql-jdbc-connecter\\sqljdbc_13.2\\enu\\auth");
                Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
            } catch (ClassNotFoundException e) {
                JOptionPane.showMessageDialog(null, "JDBC Driver not found: " + e.getMessage());
                e.printStackTrace();
            }
        }
        public static Connection getConnection() throws SQLException {
            return DriverManager.getConnection(URL);
        }
        public static void closeQuiet(AutoCloseable ac) { if (ac!=null) try{ ac.close(); } catch(Exception ignored){} }
    }

    // ---------- Product Panel ----------
    public static class ProductPanel extends JPanel {
        private DefaultTableModel model;
        private JTable table;
        private JTextField tfId, tfName, tfCategory, tfPrice, tfQty, tfBarcode, tfSupplier;
        private JTextField tfSearch;

        public ProductPanel() {
            setLayout(new BorderLayout(6,6));

            // Form
            JPanel form = new JPanel(new GridLayout(2,7,6,6));
            tfId = new JTextField(); tfName = new JTextField(); tfCategory = new JTextField();
            tfPrice = new JTextField(); tfQty = new JTextField(); tfBarcode = new JTextField(); tfSupplier = new JTextField();
            form.add(new JLabel("ProductID:")); form.add(tfId);
            form.add(new JLabel("Name:")); form.add(tfName);
            form.add(new JLabel("Category:")); form.add(tfCategory);
            form.add(new JLabel("Price:")); form.add(tfPrice);
            form.add(new JLabel("Quantity:")); form.add(tfQty);
            form.add(new JLabel("Barcode:")); form.add(tfBarcode);
            form.add(new JLabel("SupplierID:")); form.add(tfSupplier);
            JButton btnAdd = new JButton("Add"); JButton btnUpdate = new JButton("Update");
            JButton btnDelete = new JButton("Delete"); JButton btnClear = new JButton("Clear");
            form.add(btnAdd); form.add(btnUpdate); form.add(btnDelete); form.add(btnClear);

            add(form, BorderLayout.NORTH);

            // Table
            model = new DefaultTableModel(new Object[]{"ProductID","Name","Category","Price","Quantity","Barcode","SupplierID","DateAdded"}, 0) {
                public boolean isCellEditable(int r,int c){return false;}
            };
            table = new JTable(model);
            add(new JScrollPane(table), BorderLayout.CENTER);

            // Bottom: search + refresh
            JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
            tfSearch = new JTextField(20);
            JButton btnSearch = new JButton("Search Name");
            JButton btnRefresh = new JButton("Refresh");
            bottom.add(new JLabel("Search:")); bottom.add(tfSearch); bottom.add(btnSearch); bottom.add(btnRefresh);
            add(bottom, BorderLayout.SOUTH);

            // Actions
            btnAdd.addActionListener(e -> addProduct());
            btnUpdate.addActionListener(e -> updateProduct());
            btnDelete.addActionListener(e -> deleteSelectedProduct());
            btnClear.addActionListener(e -> clearForm());
            btnRefresh.addActionListener(e -> loadProducts());
            btnSearch.addActionListener(e -> searchProducts());

            table.addMouseListener(new MouseAdapter() {
                public void mouseClicked(MouseEvent e) {
                    int r = table.getSelectedRow();
                    if (r>=0) {
                        tfId.setText(model.getValueAt(r,0).toString());
                        tfName.setText(model.getValueAt(r,1).toString());
                        tfCategory.setText(model.getValueAt(r,2).toString());
                        tfPrice.setText(model.getValueAt(r,3).toString());
                        tfQty.setText(model.getValueAt(r,4).toString());
                        tfBarcode.setText(String.valueOf(model.getValueAt(r,5)));
                        tfSupplier.setText(String.valueOf(model.getValueAt(r,6)));
                        tfId.setEditable(false);
                    }
                }
            });

            loadProducts();
        }

        private void loadProducts() {
            model.setRowCount(0);
            String sql = "SELECT ProductID, Name, Category, Price, QuantityInStock, Barcode, SupplierID, DateAdded FROM dbo.Product ORDER BY ProductID";
            try (Connection con = DBUtil.getConnection();
                 Statement st = con.createStatement();
                 ResultSet rs = st.executeQuery(sql)) {
                while (rs.next()) {
                    model.addRow(new Object[]{
                            rs.getInt("ProductID"),
                            rs.getString("Name"),
                            rs.getString("Category"),
                            rs.getDouble("Price"),
                            rs.getInt("QuantityInStock"),
                            rs.getString("Barcode"),
                            rs.getObject("SupplierID"),
                            rs.getDate("DateAdded")
                    });
                }
            } catch (SQLException ex) {
                showError(ex);
            }
            tfId.setEditable(true);
        }

        private void addProduct() {
            try (Connection con = DBUtil.getConnection();
                 PreparedStatement ps = con.prepareStatement(
                         "INSERT INTO dbo.Product(ProductID, Name, Category, Price, QuantityInStock, Barcode, SupplierID) VALUES(?,?,?,?,?,?,?)")) {
                int id = Integer.parseInt(tfId.getText().trim());
                ps.setInt(1,id);
                ps.setString(2,tfName.getText().trim());
                ps.setString(3,tfCategory.getText().trim());
                ps.setDouble(4,Double.parseDouble(tfPrice.getText().trim()));
                ps.setInt(5,Integer.parseInt(tfQty.getText().trim()));
                ps.setString(6, tfBarcode.getText().trim().isEmpty()? null : tfBarcode.getText().trim());
                ps.setObject(7, tfSupplier.getText().trim().isEmpty()? null : Integer.parseInt(tfSupplier.getText().trim()), java.sql.Types.INTEGER);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, "Product added");
                loadProducts();
                clearForm();
            } catch (SQLException ex) { showError(ex);
            } catch (NumberFormatException nfe) { JOptionPane.showMessageDialog(this,"Enter numeric values for ID/Price/Qty"); }
        }

        private void updateProduct() {
            try (Connection con = DBUtil.getConnection();
                 PreparedStatement ps = con.prepareStatement(
                         "UPDATE dbo.Product SET Name=?, Category=?, Price=?, QuantityInStock=?, Barcode=?, SupplierID=? WHERE ProductID=?")) {
                ps.setString(1, tfName.getText().trim());
                ps.setString(2, tfCategory.getText().trim());
                ps.setDouble(3, Double.parseDouble(tfPrice.getText().trim()));
                ps.setInt(4, Integer.parseInt(tfQty.getText().trim()));
                ps.setString(5, tfBarcode.getText().trim().isEmpty()? null : tfBarcode.getText().trim());
                ps.setObject(6, tfSupplier.getText().trim().isEmpty()? null : Integer.parseInt(tfSupplier.getText().trim()), java.sql.Types.INTEGER);
                ps.setInt(7, Integer.parseInt(tfId.getText().trim()));
                int r = ps.executeUpdate();
                JOptionPane.showMessageDialog(this, r + " row(s) updated");
                loadProducts();
                clearForm();
            } catch (SQLException ex){ showError(ex); } catch(NumberFormatException nfe){ JOptionPane.showMessageDialog(this,"Numeric values required"); }
        }

        private void deleteSelectedProduct() {
            int r = table.getSelectedRow();
            if (r<0) { JOptionPane.showMessageDialog(this,"Select a product"); return; }
            int id = (int) model.getValueAt(r,0);
            if (JOptionPane.showConfirmDialog(this, "Delete product "+id+"?","Confirm",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION) return;
            try (Connection con = DBUtil.getConnection();
                 PreparedStatement ps = con.prepareStatement("DELETE FROM dbo.Product WHERE ProductID=?")) {
                ps.setInt(1,id); ps.executeUpdate();
                JOptionPane.showMessageDialog(this,"Deleted");
                loadProducts();
                clearForm();
            } catch (SQLException ex){ showError(ex); }
        }

        private void searchProducts() {
            String kw = tfSearch.getText().trim();
            if (kw.isEmpty()) { loadProducts(); return; }
            model.setRowCount(0);
            try (Connection con = DBUtil.getConnection();
                 PreparedStatement ps = con.prepareStatement("SELECT ProductID, Name, Category, Price, QuantityInStock, Barcode, SupplierID, DateAdded FROM dbo.Product WHERE Name LIKE ?")) {
                ps.setString(1, "%" + kw + "%");
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        model.addRow(new Object[]{
                                rs.getInt("ProductID"),
                                rs.getString("Name"),
                                rs.getString("Category"),
                                rs.getDouble("Price"),
                                rs.getInt("QuantityInStock"),
                                rs.getString("Barcode"),
                                rs.getObject("SupplierID"),
                                rs.getDate("DateAdded")
                        });
                    }
                }
            } catch (SQLException ex){ showError(ex); }
        }

        private void clearForm() {
            tfId.setText(""); tfName.setText(""); tfCategory.setText(""); tfPrice.setText(""); tfQty.setText(""); tfBarcode.setText(""); tfSupplier.setText("");
            tfId.setEditable(true);
        }

        private void showError(Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ---------- Supplier Panel ----------
    public static class SupplierPanel extends JPanel {
        private DefaultTableModel model;
        private JTable table;
        private JTextField tfId, tfName, tfPhone, tfEmail, tfAddress, tfSearch;
        public SupplierPanel() {
            setLayout(new BorderLayout(6,6));
            JPanel form = new JPanel(new GridLayout(2,5,6,6));
            tfId = new JTextField(); tfName = new JTextField(); tfPhone = new JTextField(); tfEmail = new JTextField(); tfAddress = new JTextField();
            form.add(new JLabel("SupplierID:")); form.add(tfId);
            form.add(new JLabel("Name:")); form.add(tfName);
            form.add(new JLabel("Phone:")); form.add(tfPhone);
            form.add(new JLabel("Email:")); form.add(tfEmail);
            form.add(new JLabel("Address:")); form.add(tfAddress);
            JButton btnAdd = new JButton("Add"), btnUpdate = new JButton("Update"), btnDelete = new JButton("Delete"), btnClear = new JButton("Clear");
            form.add(btnAdd); form.add(btnUpdate); form.add(btnDelete); form.add(btnClear);
            add(form, BorderLayout.NORTH);

            model = new DefaultTableModel(new Object[]{"SupplierID","SupplierName","Phone","Email","Address"},0){
                public boolean isCellEditable(int r,int c){return false;}
            };
            table = new JTable(model); add(new JScrollPane(table), BorderLayout.CENTER);

            JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
            tfSearch = new JTextField(20); JButton btnSearch = new JButton("Search"); JButton btnRefresh = new JButton("Refresh");
            bottom.add(new JLabel("Search:")); bottom.add(tfSearch); bottom.add(btnSearch); bottom.add(btnRefresh);
            add(bottom, BorderLayout.SOUTH);

            btnAdd.addActionListener(e -> addSupplier());
            btnUpdate.addActionListener(e -> updateSupplier());
            btnDelete.addActionListener(e -> deleteSupplier());
            btnClear.addActionListener(e -> clearForm());
            btnSearch.addActionListener(e -> search());
            btnRefresh.addActionListener(e -> loadSuppliers());

            table.addMouseListener(new MouseAdapter(){
                public void mouseClicked(MouseEvent e){
                    int r = table.getSelectedRow();
                    if (r>=0){
                        tfId.setText(model.getValueAt(r,0).toString());
                        tfName.setText(model.getValueAt(r,1).toString());
                        tfPhone.setText(String.valueOf(model.getValueAt(r,2)));
                        tfEmail.setText(String.valueOf(model.getValueAt(r,3)));
                        tfAddress.setText(String.valueOf(model.getValueAt(r,4)));
                        tfId.setEditable(false);
                    }
                }
            });

            loadSuppliers();
        }

        private void loadSuppliers() {
            model.setRowCount(0);
            try (Connection con = DBUtil.getConnection();
                 Statement st = con.createStatement();
                 ResultSet rs = st.executeQuery("SELECT SupplierID, SupplierName, Phone, Email, Address FROM dbo.Supplier ORDER BY SupplierID")) {
                while (rs.next()){
                    model.addRow(new Object[]{
                        rs.getInt("SupplierID"),
                        rs.getString("SupplierName"),
                        rs.getString("Phone"),
                        rs.getString("Email"),
                        rs.getString("Address")
                    });
                }
            } catch (SQLException ex){ ex.printStackTrace(); JOptionPane.showMessageDialog(this, ex.getMessage()); }
            tfId.setEditable(true);
        }

        private void addSupplier() {
            try (Connection con = DBUtil.getConnection();
                 PreparedStatement ps = con.prepareStatement("INSERT INTO dbo.Supplier(SupplierID, SupplierName, Phone, Email, Address) VALUES(?,?,?,?,?)")) {
                ps.setInt(1, Integer.parseInt(tfId.getText().trim()));
                ps.setString(2, tfName.getText().trim());
                ps.setString(3, tfPhone.getText().trim());
                ps.setString(4, tfEmail.getText().trim());
                ps.setString(5, tfAddress.getText().trim());
                ps.executeUpdate(); JOptionPane.showMessageDialog(this,"Supplier added"); loadSuppliers(); clearForm();
            } catch (SQLException ex){ showError(ex); } catch(NumberFormatException nfe){ JOptionPane.showMessageDialog(this, "Enter numeric ID"); }
        }

        private void updateSupplier() {
            try (Connection con = DBUtil.getConnection();
                 PreparedStatement ps = con.prepareStatement("UPDATE dbo.Supplier SET SupplierName=?, Phone=?, Email=?, Address=? WHERE SupplierID=?")) {
                ps.setString(1, tfName.getText().trim());
                ps.setString(2, tfPhone.getText().trim());
                ps.setString(3, tfEmail.getText().trim());
                ps.setString(4, tfAddress.getText().trim());
                ps.setInt(5, Integer.parseInt(tfId.getText().trim()));
                int r = ps.executeUpdate(); JOptionPane.showMessageDialog(this, r+" row(s) updated"); loadSuppliers(); clearForm();
            } catch (SQLException ex){ showError(ex); } catch(NumberFormatException nfe){ JOptionPane.showMessageDialog(this,"Numeric ID required"); }
        }

        private void deleteSupplier() {
            int r = table.getSelectedRow(); if (r<0){ JOptionPane.showMessageDialog(this,"Select a supplier"); return; }
            int id = (int)model.getValueAt(r,0);
            if (JOptionPane.showConfirmDialog(this,"Delete supplier "+id+"?","Confirm",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION) return;
            try (Connection con = DBUtil.getConnection(); PreparedStatement ps = con.prepareStatement("DELETE FROM dbo.Supplier WHERE SupplierID=?")) {
                ps.setInt(1,id); ps.executeUpdate(); JOptionPane.showMessageDialog(this,"Deleted"); loadSuppliers(); clearForm();
            } catch (SQLException ex){ showError(ex); }
        }

        private void search() {
            String kw = tfSearch.getText().trim(); if (kw.isEmpty()){ loadSuppliers(); return; }
            model.setRowCount(0);
            try (Connection con = DBUtil.getConnection(); PreparedStatement ps = con.prepareStatement("SELECT SupplierID, SupplierName, Phone, Email, Address FROM dbo.Supplier WHERE SupplierName LIKE ?")) {
                ps.setString(1, "%"+kw+"%"); try (ResultSet rs = ps.executeQuery()) { while (rs.next()) model.addRow(new Object[]{rs.getInt("SupplierID"), rs.getString("SupplierName"), rs.getString("Phone"), rs.getString("Email"), rs.getString("Address")}); }
            } catch (SQLException ex){ showError(ex); }
        }

        private void clearForm(){ tfId.setText(""); tfName.setText(""); tfPhone.setText(""); tfEmail.setText(""); tfAddress.setText(""); tfId.setEditable(true); }

        private void showError(Exception e){ e.printStackTrace(); JOptionPane.showMessageDialog(this, "Error: "+ e.getMessage()); }
    }

    // ---------- Sale Panel ----------
    public static class SalePanel extends JPanel {
        private DefaultTableModel model;
        private JTable table;
        private JTextField tfSaleId, tfTotalAmount, tfPayment, tfBill, tfSearch;
        public SalePanel() {
            setLayout(new BorderLayout(6,6));
            JPanel form = new JPanel(new GridLayout(2,5,6,6));
            tfSaleId = new JTextField(); tfTotalAmount = new JTextField(); tfPayment = new JTextField(); tfBill = new JTextField();
            form.add(new JLabel("SaleID:")); form.add(tfSaleId);
            form.add(new JLabel("TotalAmount:")); form.add(tfTotalAmount);
            form.add(new JLabel("PaymentMethod:")); form.add(tfPayment);
            form.add(new JLabel("BillNumber:")); form.add(tfBill);
            JButton btnAdd = new JButton("Add"); JButton btnDelete = new JButton("Delete"); JButton btnRefresh = new JButton("Refresh");
            form.add(btnAdd); form.add(btnDelete); form.add(btnRefresh);
            add(form, BorderLayout.NORTH);

            model = new DefaultTableModel(new Object[]{"SaleID","SaleDate","TotalAmount","PaymentMethod","BillNumber"},0){ public boolean isCellEditable(int r,int c){return false;} };
            table = new JTable(model); add(new JScrollPane(table), BorderLayout.CENTER);

            JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT)); tfSearch = new JTextField(20); JButton btnSearch = new JButton("SearchBill");
            bottom.add(new JLabel("Search Bill:")); bottom.add(tfSearch); bottom.add(btnSearch);
            add(bottom, BorderLayout.SOUTH);

            btnAdd.addActionListener(e -> addSale());
            btnDelete.addActionListener(e -> deleteSale());
            btnRefresh.addActionListener(e -> loadSales());
            btnSearch.addActionListener(e -> searchByBill());

            loadSales();
        }

        private void loadSales(){
            model.setRowCount(0);
            try (Connection con = DBUtil.getConnection(); Statement st = con.createStatement(); ResultSet rs = st.executeQuery("SELECT SaleID, SaleDate, TotalAmount, PaymentMethod, BillNumber FROM dbo.Sale ORDER BY SaleID")) {
                while (rs.next()) model.addRow(new Object[]{rs.getInt(1), rs.getDate(2), rs.getDouble(3), rs.getString(4), rs.getString(5)});
            } catch (SQLException ex){ ex.printStackTrace(); JOptionPane.showMessageDialog(this, ex.getMessage()); }
        }

        private void addSale() {
            try (Connection con = DBUtil.getConnection(); PreparedStatement ps = con.prepareStatement("INSERT INTO dbo.Sale(SaleID, SaleDate, TotalAmount, PaymentMethod, BillNumber) VALUES(?, GETDATE(), ?, ?, ?)")) {
                ps.setInt(1, Integer.parseInt(tfSaleId.getText().trim()));
                ps.setDouble(2, Double.parseDouble(tfTotalAmount.getText().trim()));
                ps.setString(3, tfPayment.getText().trim());
                ps.setString(4, tfBill.getText().trim());
                ps.executeUpdate(); JOptionPane.showMessageDialog(this,"Sale added"); loadSales(); clearForm();
            } catch (SQLException ex){ showError(ex); } catch(NumberFormatException nfe){ JOptionPane.showMessageDialog(this,"Enter numeric values"); }
        }

        private void deleteSale() {
            int r = table.getSelectedRow(); if (r<0) { JOptionPane.showMessageDialog(this,"Select a sale"); return; }
            int id = (int) model.getValueAt(r,0);
            if (JOptionPane.showConfirmDialog(this,"Delete sale "+id+"?","Confirm",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION) return;
            try (Connection con = DBUtil.getConnection(); PreparedStatement ps = con.prepareStatement("DELETE FROM dbo.Sale WHERE SaleID=?")) {
                ps.setInt(1,id); ps.executeUpdate(); JOptionPane.showMessageDialog(this,"Deleted"); loadSales();
            } catch (SQLException ex){ showError(ex); }
        }

        private void searchByBill() {
            String b = tfSearch.getText().trim(); if (b.isEmpty()){ loadSales(); return; }
            model.setRowCount(0);
            try (Connection con = DBUtil.getConnection(); PreparedStatement ps = con.prepareStatement("SELECT SaleID, SaleDate, TotalAmount, PaymentMethod, BillNumber FROM dbo.Sale WHERE BillNumber LIKE ?")) {
                ps.setString(1, "%"+b+"%"); try (ResultSet rs = ps.executeQuery()){ while (rs.next()) model.addRow(new Object[]{rs.getInt(1), rs.getDate(2), rs.getDouble(3), rs.getString(4), rs.getString(5)}); }
            } catch (SQLException ex){ showError(ex); }
        }

        private void clearForm(){ tfSaleId.setText(""); tfTotalAmount.setText(""); tfPayment.setText(""); tfBill.setText(""); }
        private void showError(Exception e){ e.printStackTrace(); JOptionPane.showMessageDialog(this, "Error: " + e.getMessage()); }
    }

    // ---------- SaleProduct Panel ----------
    public static class SaleProductPanel extends JPanel {
        private DefaultTableModel model;
        private JTable table;
        private JTextField tfSaleId, tfProductId, tfBarcode, tfQty, tfSearch;
        public SaleProductPanel() {
            setLayout(new BorderLayout(6,6));
            JPanel form = new JPanel(new GridLayout(2,5,6,6));
            tfSaleId = new JTextField(); tfProductId = new JTextField(); tfBarcode = new JTextField(); tfQty = new JTextField();
            form.add(new JLabel("SaleID:")); form.add(tfSaleId);
            form.add(new JLabel("ProductID:")); form.add(tfProductId);
            form.add(new JLabel("Barcode:")); form.add(tfBarcode);
            form.add(new JLabel("Quantity:")); form.add(tfQty);
            JButton btnAdd = new JButton("Add Item"); JButton btnDelete = new JButton("Delete Item"); JButton btnCommitSale = new JButton("Commit Sale (txn)");
            form.add(btnAdd); form.add(btnDelete); form.add(btnCommitSale);
            add(form, BorderLayout.NORTH);

            model = new DefaultTableModel(new Object[]{"SaleID","ProductID","Barcode","Quantity"},0){ public boolean isCellEditable(int r,int c){return false;} };
            table = new JTable(model); add(new JScrollPane(table), BorderLayout.CENTER);

            JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
            tfSearch = new JTextField(20); JButton btnSearch = new JButton("SearchSale"); JButton btnRefresh = new JButton("Refresh");
            bottom.add(new JLabel("Search SaleID:")); bottom.add(tfSearch); bottom.add(btnSearch); bottom.add(btnRefresh);
            add(bottom, BorderLayout.SOUTH);

            btnAdd.addActionListener(e -> addItem());
            btnDelete.addActionListener(e -> deleteItem());
            btnRefresh.addActionListener(e -> loadItems());
            btnSearch.addActionListener(e -> searchSale());
            btnCommitSale.addActionListener(e -> performCommitSale());

            loadItems();
        }

        private void loadItems(){
            model.setRowCount(0);
            try (Connection con = DBUtil.getConnection(); Statement st = con.createStatement(); ResultSet rs = st.executeQuery("SELECT SaleID, ProductID, Barcode, Quantity FROM dbo.Sale_Product ORDER BY SaleID")) {
                while (rs.next()) model.addRow(new Object[]{rs.getInt(1), rs.getInt(2), rs.getString(3), rs.getInt(4)});
            } catch (SQLException ex){ ex.printStackTrace(); JOptionPane.showMessageDialog(this, ex.getMessage()); }
        }

        private void addItem() {
            try (Connection con = DBUtil.getConnection(); PreparedStatement ps = con.prepareStatement("INSERT INTO dbo.Sale_Product(SaleID, ProductID, Barcode, Quantity) VALUES(?,?,?,?)")) {
                ps.setInt(1, Integer.parseInt(tfSaleId.getText().trim()));
                ps.setInt(2, Integer.parseInt(tfProductId.getText().trim()));
                String bar = tfBarcode.getText().trim(); ps.setString(3, bar.isEmpty()? null : bar);
                ps.setInt(4, Integer.parseInt(tfQty.getText().trim()));
                ps.executeUpdate(); JOptionPane.showMessageDialog(this,"Item added"); loadItems(); clearForm();
            } catch (SQLException ex){ showError(ex); } catch(NumberFormatException nfe){ JOptionPane.showMessageDialog(this,"Numeric values required"); }
        }

        private void deleteItem() {
            int r = table.getSelectedRow(); if (r<0){ JOptionPane.showMessageDialog(this,"Select item"); return; }
            int saleId = (int) model.getValueAt(r,0); int prodId = (int) model.getValueAt(r,1);
            if (JOptionPane.showConfirmDialog(this,"Delete this sale_item?","Confirm",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION) return;
            try (Connection con = DBUtil.getConnection(); PreparedStatement ps = con.prepareStatement("DELETE FROM dbo.Sale_Product WHERE SaleID=? AND ProductID=?")) {
                ps.setInt(1,saleId); ps.setInt(2,prodId); ps.executeUpdate(); JOptionPane.showMessageDialog(this,"Deleted"); loadItems();
            } catch (SQLException ex){ showError(ex); }
        }

        private void searchSale() {
            String s = tfSearch.getText().trim(); if (s.isEmpty()){ loadItems(); return; }
            model.setRowCount(0);
            try (Connection con = DBUtil.getConnection(); PreparedStatement ps = con.prepareStatement("SELECT SaleID, ProductID, Barcode, Quantity FROM dbo.Sale_Product WHERE SaleID=?")) {
                ps.setInt(1, Integer.parseInt(s)); try (ResultSet rs = ps.executeQuery()) { while (rs.next()) model.addRow(new Object[]{rs.getInt(1), rs.getInt(2), rs.getString(3), rs.getInt(4)}); }
            } catch (SQLException ex){ showError(ex); }
        }

        private void clearForm(){ tfSaleId.setText(""); tfProductId.setText(""); tfBarcode.setText(""); tfQty.setText(""); }

        // Transactional commit example: insert sale, insert sale_items from UI rows with that SaleID, decrement Product.QuantityInStock
        private void performCommitSale() {
            String sidStr = JOptionPane.showInputDialog(this, "Enter SaleID to commit (must exist in Sale table):");
            if (sidStr==null || sidStr.trim().isEmpty()) return;
            int saleId = Integer.parseInt(sidStr.trim());
            // Gather items from table with this saleId
            List<Item> items = new ArrayList<>();
            try (Connection con = DBUtil.getConnection();
                 PreparedStatement ps = con.prepareStatement("SELECT ProductID, Quantity FROM dbo.Sale_Product WHERE SaleID=?")) {
                ps.setInt(1, saleId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) items.add(new Item(rs.getInt(1), rs.getInt(2)));
                }
            } catch (SQLException ex) { showError(ex); return; }

            if (items.isEmpty()) { JOptionPane.showMessageDialog(this,"No items for this SaleID"); return; }

            // Start transaction: reduce product qty only if enough stock
            Connection con = null;
            try {
                con = DBUtil.getConnection();
                con.setAutoCommit(false);

                // Check stock first
                try (PreparedStatement check = con.prepareStatement("SELECT QuantityInStock FROM dbo.Product WHERE ProductID=?")) {
                    for (Item it : items) {
                        check.setInt(1, it.productId);
                        try (ResultSet rs = check.executeQuery()) {
                            if (!rs.next()) throw new SQLException("Product " + it.productId + " not found");
                            int stock = rs.getInt(1);
                            if (stock < it.qty) throw new SQLException("Insufficient stock for product " + it.productId);
                        }
                    }
                }

                // Decrement stock and commit
                try (PreparedStatement upd = con.prepareStatement("UPDATE dbo.Product SET QuantityInStock = QuantityInStock - ? WHERE ProductID = ?")) {
                    for (Item it: items) {
                        upd.setInt(1, it.qty);
                        upd.setInt(2, it.productId);
                        upd.executeUpdate();
                    }
                }

                con.commit();
                JOptionPane.showMessageDialog(this, "Sale committed: stock updated and transaction committed.");
                loadItems();
            } catch (SQLException ex) {
                try { if (con!=null) con.rollback(); } catch(Exception ignore){}
                showError(ex);
            } finally { DBUtil.closeQuiet(con); }
        }

        class Item { int productId, qty; Item(int p,int q){productId=p; qty=q;} }
        private void showError(Exception e){ e.printStackTrace(); JOptionPane.showMessageDialog(this, "Error: "+e.getMessage()); }
    }

    // ---------- Main App ----------
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Inventory Management System - Mini GUI");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            JTabbedPane tabs = new JTabbedPane();
            tabs.addTab("Products", new ProductPanel());
            tabs.addTab("Suppliers", new SupplierPanel());
            tabs.addTab("Sales", new SalePanel());
            tabs.addTab("Sale Items", new SaleProductPanel());
            frame.add(tabs);
            frame.setSize(1000, 650);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
