package com.inventory.dao;

import com.inventory.ai.DemandForecaster;
import com.inventory.db.DBConnection;
import com.inventory.model.Product;

import java.sql.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class InventoryDAO {

    public List<Product> getAllProductsWithForecast() throws SQLException {
        List<Product> list = new ArrayList<>();
        String sql = """
            SELECT p.product_id, p.sku, p.name, p.category, p.unit_price, p.cost_price,
                   p.current_stock, p.supplier_id, s.name AS supplier_name, s.lead_time_days
            FROM products p
            JOIN suppliers s ON p.supplier_id = s.supplier_id
            ORDER BY p.product_id ASC
            """;

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Product p = new Product();
                p.productId = rs.getInt("product_id");
                p.sku = rs.getString("sku");
                p.name = rs.getString("name");
                p.category = rs.getString("category");
                p.unitPrice = rs.getDouble("unit_price");
                p.costPrice = rs.getDouble("cost_price");
                p.currentStock = rs.getInt("current_stock");
                p.supplierId = rs.getInt("supplier_id");
                p.supplierName = rs.getString("supplier_name");
                p.leadTimeDays = rs.getInt("lead_time_days");

                double[] dailySales14 = getLast14DaysSales(conn, p.productId);
                DemandForecaster.analyze(p, dailySales14);
                list.add(p);
            }
        }
        return list;
    }

    private double[] getLast14DaysSales(Connection conn, int productId) throws SQLException {
        double[] series = new double[14];
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(13);

        String sql = """
            SELECT sale_date, SUM(quantity_sold) AS total_qty
            FROM sales_history
            WHERE product_id = ? AND sale_date >= ?
            GROUP BY sale_date
            """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            ps.setDate(2, Date.valueOf(start));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LocalDate d = rs.getDate("sale_date").toLocalDate();
                    int idx = (int) ChronoUnit.DAYS.between(start, d);
                    if (idx >= 0 && idx < 14) {
                        series[idx] = rs.getDouble("total_qty");
                    }
                }
            }
        }
        return series;
    }

    public void addProduct(String sku, String name, String category, double unitPrice,
                           double costPrice, int initialStock, int supplierId) throws SQLException {
        String insertProduct = """
            INSERT INTO products (sku, name, category, unit_price, cost_price, current_stock, supplier_id)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(insertProduct, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, sku);
            ps.setString(2, name);
            ps.setString(3, category);
            ps.setDouble(4, unitPrice);
            ps.setDouble(5, costPrice);
            ps.setInt(6, initialStock);
            ps.setInt(7, supplierId);
            ps.executeUpdate();
        }
    }

    public boolean recordSale(int productId, int quantity) throws SQLException {
        String selectSql = "SELECT current_stock, unit_price FROM products WHERE product_id = ? FOR UPDATE";
        String updateSql = "UPDATE products SET current_stock = current_stock - ? WHERE product_id = ?";
        String insertSale = "INSERT INTO sales_history (product_id, quantity_sold, sale_date, revenue) VALUES (?, ?, CURDATE(), ?)";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int stock;
                double price;
                try (PreparedStatement psSel = conn.prepareStatement(selectSql)) {
                    psSel.setInt(1, productId);
                    try (ResultSet rs = psSel.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return false;
                        }
                        stock = rs.getInt("current_stock");
                        price = rs.getDouble("unit_price");
                    }
                }

                if (stock < quantity || quantity <= 0) {
                    conn.rollback();
                    return false;
                }

                try (PreparedStatement psUpd = conn.prepareStatement(updateSql)) {
                    psUpd.setInt(1, quantity);
                    psUpd.setInt(2, productId);
                    psUpd.executeUpdate();
                }

                try (PreparedStatement psIns = conn.prepareStatement(insertSale)) {
                    psIns.setInt(1, productId);
                    psIns.setInt(2, quantity);
                    psIns.setDouble(3, price * quantity);
                    psIns.executeUpdate();
                }

                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void restockProduct(int productId, int addQty) throws SQLException {
        String sql = "UPDATE products SET current_stock = current_stock + ? WHERE product_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, addQty);
            ps.setInt(2, productId);
            ps.executeUpdate();
        }
    }

    public void deleteProduct(int productId) throws SQLException {
        String sql = "DELETE FROM products WHERE product_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            ps.executeUpdate();
        }
    }
}
