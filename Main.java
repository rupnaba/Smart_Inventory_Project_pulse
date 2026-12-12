package com.inventory;

import com.inventory.dao.InventoryDAO;
import com.inventory.model.Product;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Main {

    private static final int PORT = 8080;
    private static final InventoryDAO dao = new InventoryDAO();

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

        server.createContext("/api/products", Main::handleProducts);
        server.createContext("/api/sales", Main::handleSales);
        server.createContext("/api/restock", Main::handleRestock);
        server.createContext("/", Main::handleStaticFiles);

        server.setExecutor(null);
        server.start();
        System.out.println("=========================================================");
        System.out.println(" Smart Inventory & Demand Forecasting System Running!");
        System.out.println(" Open in Browser: http://localhost:" + PORT);
        System.out.println("=========================================================");
    }

    private static void handleProducts(HttpExchange ex) throws IOException {
        try {
            String method = ex.getRequestMethod();
            if ("GET".equalsIgnoreCase(method)) {
                List<Product> products = dao.getAllProductsWithForecast();
                sendJson(ex, 200, toJsonArray(products));
            } else if ("POST".equalsIgnoreCase(method)) {
                Map<String, String> data = parseFlatJson(readBody(ex));
                dao.addProduct(
                    data.getOrDefault("sku", "SKU-" + System.currentTimeMillis() % 10000),
                    data.getOrDefault("name", "Unnamed Product"),
                    data.getOrDefault("category", "General"),
                    Double.parseDouble(data.getOrDefault("unitPrice", "50.0")),
                    Double.parseDouble(data.getOrDefault("costPrice", "25.0")),
                    Integer.parseInt(data.getOrDefault("currentStock", "20")),
                    Integer.parseInt(data.getOrDefault("supplierId", "1"))
                );
                sendJson(ex, 201, "{\"status\":\"created\"}");
            } else if ("DELETE".equalsIgnoreCase(method)) {
                String query = ex.getRequestURI().getQuery();
                int id = Integer.parseInt(query.replace("id=", ""));
                dao.deleteProduct(id);
                sendJson(ex, 200, "{\"status\":\"deleted\"}");
            } else {
                sendJson(ex, 405, "{\"error\":\"Method not allowed\"}");
            }
        } catch (Exception e) {
            e.printStackTrace();
            sendJson(ex, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
        }
    }

    private static void handleSales(HttpExchange ex) throws IOException {
        try {
            if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
                sendJson(ex, 405, "{\"error\":\"Method not allowed\"}");
                return;
            }
            Map<String, String> data = parseFlatJson(readBody(ex));
            int productId = Integer.parseInt(data.get("productId"));
            int quantity = Integer.parseInt(data.get("quantity"));

            boolean ok = dao.recordSale(productId, quantity);
            if (ok) {
                sendJson(ex, 200, "{\"status\":\"sale_recorded\"}");
            } else {
                sendJson(ex, 400, "{\"error\":\"Insufficient stock or invalid product\"}");
            }
        } catch (Exception e) {
            e.printStackTrace();
            sendJson(ex, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
        }
    }

    private static void handleRestock(HttpExchange ex) throws IOException {
        try {
            if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
                sendJson(ex, 405, "{\"error\":\"Method not allowed\"}");
                return;
            }
            Map<String, String> data = parseFlatJson(readBody(ex));
            int productId = Integer.parseInt(data.get("productId"));
            int quantity = Integer.parseInt(data.get("quantity"));

            dao.restockProduct(productId, quantity);
            sendJson(ex, 200, "{\"status\":\"restocked\"}");
        } catch (Exception e) {
            e.printStackTrace();
            sendJson(ex, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
        }
    }

    private static void handleStaticFiles(HttpExchange ex) throws IOException {
        String reqPath = ex.getRequestURI().getPath();
        if ("/".equals(reqPath)) reqPath = "/index.html";

        Path filePath = Paths.get("web" + reqPath).normalize();
        if (!filePath.startsWith(Paths.get("web")) || !Files.exists(filePath)) {
            byte[] notFound = "404 Not Found".getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(404, notFound.length);
            try (OutputStream os = ex.getResponseBody()) { os.write(notFound); }
            return;
        }

        String contentType = "text/plain";
        if (reqPath.endsWith(".html")) contentType = "text/html; charset=UTF-8";
        else if (reqPath.endsWith(".css")) contentType = "text/css; charset=UTF-8";
        else if (reqPath.endsWith(".js")) contentType = "application/javascript; charset=UTF-8";

        byte[] bytes = Files.readAllBytes(filePath);
        ex.getResponseHeaders().set("Content-Type", contentType);
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String readBody(HttpExchange ex) throws IOException {
        try (InputStream is = ex.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void sendJson(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static Map<String, String> parseFlatJson(String json) {
        Map<String, String> map = new HashMap<>();
        Pattern p = Pattern.compile("\"([^\"]+)\"\\s*:\\s*(?:\"([^\"]*)\"|([0-9.-]+))");
        Matcher m = p.matcher(json);
        while (m.find()) {
            String key = m.group(1);
            String val = (m.group(2) != null) ? m.group(2) : m.group(3);
            map.put(key, val);
        }
        return map;
    }

    private static String toJsonArray(List<Product> products) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < products.size(); i++) {
            Product p = products.get(i);
            sb.append("{")
              .append("\"productId\":").append(p.productId).append(",")
              .append("\"sku\":\"").append(escapeJson(p.sku)).append("\",")
              .append("\"name\":\"").append(escapeJson(p.name)).append("\",")
              .append("\"category\":\"").append(escapeJson(p.category)).append("\",")
              .append("\"unitPrice\":").append(p.unitPrice).append(",")
              .append("\"costPrice\":").append(p.costPrice).append(",")
              .append("\"currentStock\":").append(p.currentStock).append(",")
              .append("\"supplierName\":\"").append(escapeJson(p.supplierName)).append("\",")
              .append("\"leadTimeDays\":").append(p.leadTimeDays).append(",")
              .append("\"predictedNext7Days\":").append(p.predictedNext7Days).append(",")
              .append("\"dailyBurnRate\":").append(p.dailyBurnRate).append(",")
              .append("\"safetyStock\":").append(p.safetyStock).append(",")
              .append("\"reorderPoint\":").append(p.reorderPoint).append(",")
              .append("\"recommendedOrderQty\":").append(p.recommendedOrderQty).append(",")
              .append("\"daysUntilStockout\":").append(p.daysUntilStockout).append(",")
              .append("\"riskStatus\":\"").append(p.riskStatus).append("\",")
              .append("\"trendDirection\":\"").append(p.trendDirection).append("\",")
              .append("\"historical14Days\":").append(doubleArrayToJson(p.historical14Days)).append(",")
              .append("\"forecast7Days\":").append(doubleArrayToJson(p.forecast7Days))
              .append("}");
            if (i < products.size() - 1) sb.append(",");
        }
        sb.append("]");
        return sb.toString();
    }

    private static String doubleArrayToJson(double[] arr) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < arr.length; i++) {
            sb.append(arr[i]);
            if (i < arr.length - 1) sb.append(",");
        }
        return sb.append("]").toString();
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
