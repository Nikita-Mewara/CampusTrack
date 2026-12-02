package com.campustrack.servlet;

import com.campustrack.dao.ItemDAO;
import com.campustrack.model.FoundItem;
import com.campustrack.model.Item;
import com.campustrack.model.ItemStatus;
import com.campustrack.model.LostItem;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ============================================================================
 * MANDATORY CONCEPT F: SERVLET TESTING RUNNER
 * StandaloneServletRunner allows immediate local execution and testing of the
 * servlet endpoints (doGet and doPost) without requiring Apache Tomcat to be
 * pre-installed.
 *
 * For full Apache Tomcat deployment, use the standard webapp/ directory and web.xml.
 * ============================================================================
 */
public class StandaloneServletRunner {

    private static final int PORT = 8080;

    public static void main(String[] args) {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
            ItemDAO itemDAO = new ItemDAO();

            server.createContext("/", new RootHandler());
            server.createContext("/items", new ItemsHandler(itemDAO));

            server.setExecutor(null); // Default single/multi-thread executor
            server.start();

            System.out.println("==================================================================");
            System.out.println(" CampusTrack Web Servlet Server Started Successfully!");
            System.out.println(" Web Portal URL:  http://localhost:" + PORT + "/items");
            System.out.println(" JSON API URL:    http://localhost:" + PORT + "/items?format=json");
            System.out.println(" Press Ctrl+C in terminal to stop server.");
            System.out.println("==================================================================");

        } catch (Exception e) {
            System.err.println("Failed to start embedded web server: " + e.getMessage());
            e.printStackTrace();
        }
    }

    static class RootHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if ("/".equals(path) || "/index.html".equals(path)) {
                exchange.getResponseHeaders().set("Location", "/items");
                exchange.sendResponseHeaders(302, -1);
            } else {
                exchange.sendResponseHeaders(404, -1);
            }
        }
    }

    static class ItemsHandler implements HttpHandler {
        private final ItemDAO itemDAO;

        public ItemsHandler(ItemDAO itemDAO) {
            this.itemDAO = itemDAO;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String method = exchange.getRequestMethod();
            Map<String, String> queryParams = parseQuery(exchange.getRequestURI().getRawQuery());

            if ("GET".equalsIgnoreCase(method)) {
                handleGet(exchange, queryParams);
            } else if ("POST".equalsIgnoreCase(method)) {
                handlePost(exchange);
            } else {
                exchange.sendResponseHeaders(405, -1);
            }
        }

        private void handleGet(HttpExchange exchange, Map<String, String> queryParams) throws IOException {
            String typeParam = queryParams.get("type");
            String searchParam = queryParams.get("search");
            String format = queryParams.get("format");

            try {
                List<Item> items;
                if (searchParam != null && !searchParam.trim().isEmpty()) {
                    items = itemDAO.searchItems(searchParam.trim());
                } else if (typeParam != null && ("LOST".equalsIgnoreCase(typeParam) || "FOUND".equalsIgnoreCase(typeParam))) {
                    items = itemDAO.getItemsByType(typeParam.toUpperCase());
                } else {
                    items = itemDAO.getAllItems();
                }

                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                if ("json".equalsIgnoreCase(format)) {
                    exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
                    renderJson(buffer, items);
                } else {
                    exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                    renderHtml(buffer, items, typeParam);
                }

                byte[] bytes = buffer.toByteArray();
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }

            } catch (Exception e) {
                String error = "<html><body><h3>500 Internal Server Error</h3><p>" + e.getMessage() + "</p></body></html>";
                byte[] b = error.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(500, b.length);
                exchange.getResponseBody().write(b);
            }
        }

        private void handlePost(HttpExchange exchange) throws IOException {
            byte[] bodyBytes = exchange.getRequestBody().readAllBytes();
            String bodyStr = new String(bodyBytes, StandardCharsets.UTF_8);
            Map<String, String> form = parseQuery(bodyStr);

            String itemType = form.get("itemType");
            String name = form.get("name");
            String category = form.get("category");
            String location = form.get("location");
            String description = form.get("description");
            String contactPhone = form.get("contactPhone");

            if (name == null || name.trim().isEmpty() || location == null || location.trim().isEmpty()) {
                String msg = "<html><body><h3>400 Bad Request</h3><p>Missing required parameters.</p><p><a href='/items'>Back</a></p></body></html>";
                byte[] b = msg.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(400, b.length);
                exchange.getResponseBody().write(b);
                return;
            }

            String currentDateTime = new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date());
            Item newItem;
            if ("LOST".equalsIgnoreCase(itemType)) {
                newItem = new LostItem(0, 1, name, category, description, location, currentDateTime, ItemStatus.OPEN, 0.0, contactPhone);
            } else {
                newItem = new FoundItem(0, 4, name, category, description, location, currentDateTime, ItemStatus.OPEN, "Locker Desk", contactPhone);
            }

            try {
                int newId = itemDAO.insertItem(newItem);
                String successHtml = "<!DOCTYPE html><html><body style='font-family:sans-serif;padding:30px;background:#f0fff4;'>" +
                        "<div style='background:white;padding:25px;border-radius:8px;max-width:600px;margin:0 auto;border:1px solid #9ae6b4;'>" +
                        "<h2 style='color:#276749;'>Report Received Successfully via HTTP POST!</h2>" +
                        "<p>Item <strong>" + name + "</strong> recorded with new ID <strong>#" + newId + "</strong>.</p>" +
                        "<p><a href='/items' style='display:inline-block;padding:8px 16px;background:#2b6cb0;color:white;text-decoration:none;border-radius:4px;'>Return to Catalog</a></p>" +
                        "</div></body></html>";

                byte[] b = successHtml.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                exchange.sendResponseHeaders(200, b.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(b);
                }

            } catch (Exception e) {
                String error = "<html><body><h3>500 Error</h3><p>" + e.getMessage() + "</p></body></html>";
                byte[] b = error.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(500, b.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(b);
                }
            }
        }

        private void renderHtml(ByteArrayOutputStream out, List<Item> items, String currentType) throws IOException {
            StringBuilder sb = new StringBuilder();
            sb.append("<!DOCTYPE html><html><head><title>CampusTrack Web Portal</title>");
            sb.append("<style>");
            sb.append("body { font-family: 'Segoe UI', Arial, sans-serif; background-color: #f7fafc; margin: 0; padding: 20px; }");
            sb.append(".container { max-width: 1000px; margin: 0 auto; background: white; border-radius: 8px; padding: 25px; box-shadow: 0 4px 6px rgba(0,0,0,0.1); }");
            sb.append(".header { background: #1a365d; color: white; padding: 20px; border-radius: 6px; margin-bottom: 20px; }");
            sb.append(".header h1 { margin: 0; font-size: 24px; }");
            sb.append(".header p { margin: 5px 0 0 0; color: #cbd5e0; }");
            sb.append(".filter-bar { display: flex; gap: 10px; margin-bottom: 20px; flex-wrap: wrap; }");
            sb.append(".filter-bar a { text-decoration: none; padding: 8px 16px; background: #edf2f7; color: #2d3748; border-radius: 4px; font-weight: bold; }");
            sb.append(".filter-bar a.active { background: #2b6cb0; color: white; }");
            sb.append("table { width: 100%; border-collapse: collapse; margin-top: 15px; }");
            sb.append("th, td { padding: 12px; text-align: left; border-bottom: 1px solid #e2e8f0; }");
            sb.append("th { background-color: #edf2f7; color: #4a5568; }");
            sb.append(".badge-lost { background: #fed7d7; color: #9b2c2c; padding: 3px 8px; border-radius: 12px; font-size: 11px; font-weight: bold; }");
            sb.append(".badge-found { background: #c6f6d5; color: #22543d; padding: 3px 8px; border-radius: 12px; font-size: 11px; font-weight: bold; }");
            sb.append(".report-box { background: #ebf8ff; padding: 20px; border-radius: 6px; margin-top: 30px; border: 1px solid #bee3f8; }");
            sb.append("input, select, textarea { width: 100%; padding: 8px; margin: 6px 0; border: 1px solid #cbd5e0; border-radius: 4px; box-sizing: border-box; }");
            sb.append("button { background: #2b6cb0; color: white; border: none; padding: 10px 20px; border-radius: 4px; font-weight: bold; cursor: pointer; }");
            sb.append("button:hover { background: #2c5282; }");
            sb.append("</style></head><body>");

            sb.append("<div class='container'>");
            sb.append("<div class='header'>");
            sb.append("<h1>CampusTrack Web Portal</h1>");
            sb.append("<p>MANDATORY CONCEPT F: Servlet Integration (HttpServlet doGet & doPost)</p>");
            sb.append("</div>");

            sb.append("<div class='filter-bar'>");
            sb.append("<a href='/items?type=ALL'").append(currentType == null || "ALL".equalsIgnoreCase(currentType) ? " class='active'" : "").append(">All Items</a>");
            sb.append("<a href='/items?type=LOST'").append("LOST".equalsIgnoreCase(currentType) ? " class='active'" : "").append(">Lost Items</a>");
            sb.append("<a href='/items?type=FOUND'").append("FOUND".equalsIgnoreCase(currentType) ? " class='active'" : "").append(">Found Items</a>");
            sb.append("<a href='/items?format=json' target='_blank'>View as JSON API</a>");
            sb.append("</div>");

            sb.append("<table>");
            sb.append("<thead><tr><th>ID</th><th>Type</th><th>Name</th><th>Category</th><th>Location</th><th>Status</th><th>Description</th></tr></thead><tbody>");
            for (Item item : items) {
                String badge = "LOST".equalsIgnoreCase(item.getItemType()) ? "badge-lost" : "badge-found";
                sb.append("<tr><td>#").append(item.getItemId()).append("</td>")
                        .append("<td><span class='").append(badge).append("'>").append(item.getItemType()).append("</span></td>")
                        .append("<td><strong>").append(item.getName()).append("</strong></td>")
                        .append("<td>").append(item.getCategory()).append("</td>")
                        .append("<td>").append(item.getLocation()).append("</td>")
                        .append("<td>").append(item.getStatus().getDisplayLabel()).append("</td>")
                        .append("<td>").append(item.getDescription()).append("</td></tr>");
            }
            sb.append("</tbody></table>");

            // Form for testing POST
            sb.append("<div class='report-box'>");
            sb.append("<h3>Report Item via HTTP POST (Servlet Form)</h3>");
            sb.append("<form method='POST' action='/items'>");
            sb.append("<label>Type:</label><select name='itemType'><option value='LOST'>Lost Item</option><option value='FOUND'>Found Item</option></select>");
            sb.append("<label>Item Name:</label><input type='text' name='name' placeholder='e.g., Casio Calculator, ID Card' required>");
            sb.append("<label>Category:</label><select name='category'>");
            sb.append("<option value='Electronics'>Electronics</option><option value='ID Cards'>ID Cards</option><option value='Wallets'>Wallets</option><option value='Keys'>Keys</option><option value='Bags'>Bags</option><option value='Accessories'>Accessories</option></select>");
            sb.append("<label>Location:</label><input type='text' name='location' placeholder='e.g. SJT 4th floor, Library' required>");
            sb.append("<label>Description:</label><textarea name='description' rows='3' placeholder='Details and identifying marks' required></textarea>");
            sb.append("<label>Contact / Custody Desk:</label><input type='text' name='contactPhone' placeholder='Phone or Locker #'>");
            sb.append("<button type='submit'>Submit Item via HTTP POST</button>");
            sb.append("</form></div>");

            sb.append("</div></body></html>");
            out.write(sb.toString().getBytes(StandardCharsets.UTF_8));
        }

        private void renderJson(ByteArrayOutputStream out, List<Item> items) throws IOException {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < items.size(); i++) {
                Item item = items.get(i);
                sb.append(String.format("{\"id\":%d,\"type\":\"%s\",\"name\":\"%s\",\"category\":\"%s\",\"location\":\"%s\",\"status\":\"%s\"}",
                        item.getItemId(), item.getItemType(),
                        item.getName().replace("\"", "\\\""),
                        item.getCategory().replace("\"", "\\\""),
                        item.getLocation().replace("\"", "\\\""),
                        item.getStatus().name()));
                if (i < items.size() - 1) sb.append(",");
            }
            sb.append("]");
            out.write(sb.toString().getBytes(StandardCharsets.UTF_8));
        }

        private Map<String, String> parseQuery(String query) {
            Map<String, String> map = new HashMap<>();
            if (query == null || query.isEmpty()) return map;
            String[] pairs = query.split("&");
            for (String pair : pairs) {
                int idx = pair.indexOf("=");
                if (idx > 0) {
                    try {
                        String key = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                        String value = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                        map.put(key, value);
                    } catch (Exception ignored) {}
                }
            }
            return map;
        }
    }
}
