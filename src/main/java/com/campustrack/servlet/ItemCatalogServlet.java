package com.campustrack.servlet;

import com.campustrack.dao.ItemDAO;
import com.campustrack.exception.CampusTrackException;
import com.campustrack.model.FoundItem;
import com.campustrack.model.Item;
import com.campustrack.model.ItemStatus;
import com.campustrack.model.LostItem;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * ============================================================================
 * MANDATORY CONCEPT F: SERVLET INTEGRATION
 * Web component handling HTTP requests (GET and POST) for CampusTrack.
 * 
 * Extends HttpServlet and integrates directly with the existing ItemDAO
 * and domain business layer without duplicating logic.
 * Deployable to Apache Tomcat or run via StandaloneServletRunner.
 * ============================================================================
 */
@WebServlet(name = "ItemCatalogServlet", urlPatterns = {"/items", "/items/*"})
public class ItemCatalogServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private ItemDAO itemDAO;

    @Override
    public void init() throws ServletException {
        super.init();
        this.itemDAO = new ItemDAO();
    }

    /**
     * HTTP GET: Handles viewing, filtering, and searching items via web.
     * Supported parameters:
     * - type: 'ALL', 'LOST', 'FOUND'
     * - category: 'Electronics', 'ID Cards', etc.
     * - search: free text search query
     * - format: 'html' (default) or 'json'
     */
    @Override
    public void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String typeParam = req.getParameter("type");
        String categoryParam = req.getParameter("category");
        String searchParam = req.getParameter("search");
        String format = req.getParameter("format");

        try {
            List<Item> items;
            if (searchParam != null && !searchParam.trim().isEmpty()) {
                items = itemDAO.searchItems(searchParam.trim());
            } else if (categoryParam != null && !categoryParam.trim().isEmpty() && !"ALL".equalsIgnoreCase(categoryParam)) {
                items = itemDAO.getItemsByCategory(categoryParam.trim());
            } else if (typeParam != null && ("LOST".equalsIgnoreCase(typeParam) || "FOUND".equalsIgnoreCase(typeParam))) {
                items = itemDAO.getItemsByType(typeParam.toUpperCase());
            } else {
                items = itemDAO.getAllItems();
            }

            if ("json".equalsIgnoreCase(format)) {
                renderJson(resp, items);
            } else {
                renderHtmlCatalog(resp, items, typeParam, searchParam);
            }

        } catch (CampusTrackException e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            renderError(resp, "Failed to load inventory: " + e.getMessage());
        }
    }

    /**
     * HTTP POST: Handles web form submissions for reporting lost or found items.
     * Validates form inputs, maps to domain models, and persists via ItemDAO.
     */
    @Override
    public void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String itemType = req.getParameter("itemType");
        String name = req.getParameter("name");
        String category = req.getParameter("category");
        String location = req.getParameter("location");
        String description = req.getParameter("description");
        String rewardStr = req.getParameter("reward");
        String contactPhone = req.getParameter("contactPhone");
        String storageLocation = req.getParameter("storageLocation");
        String foundByName = req.getParameter("foundByName");

        // Server-Side Form Validation
        StringBuilder errors = new StringBuilder();
        if (name == null || name.trim().isEmpty()) errors.append("Item name is required. ");
        if (category == null || category.trim().isEmpty()) errors.append("Category is required. ");
        if (location == null || location.trim().isEmpty()) errors.append("Location is required. ");
        if (description == null || description.trim().isEmpty()) errors.append("Description is required. ");
        if (itemType == null || (!itemType.equalsIgnoreCase("LOST") && !itemType.equalsIgnoreCase("FOUND"))) {
            errors.append("Valid item type (LOST or FOUND) is required. ");
        }

        if (errors.length() > 0) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            renderError(resp, "Form Validation Failed: " + errors.toString());
            return;
        }

        String currentDateTime = new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date());

        Item newItem;
        if ("LOST".equalsIgnoreCase(itemType)) {
            double reward = 0.0;
            try {
                if (rewardStr != null && !rewardStr.trim().isEmpty()) {
                    reward = Double.parseDouble(rewardStr.trim());
                }
            } catch (NumberFormatException ignored) {}
            newItem = new LostItem(0, 1, name.trim(), category.trim(), description.trim(),
                    location.trim(), currentDateTime, ItemStatus.OPEN, reward, contactPhone);
        } else {
            newItem = new FoundItem(0, 4, name.trim(), category.trim(), description.trim(),
                    location.trim(), currentDateTime, ItemStatus.OPEN, storageLocation, foundByName);
        }

        try {
            int newId = itemDAO.insertItem(newItem);
            renderSuccess(resp, newItem, newId);
        } catch (CampusTrackException e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            renderError(resp, "Database Error during item report: " + e.getMessage());
        }
    }

    private void renderHtmlCatalog(HttpServletResponse resp, List<Item> items, String currentType, String search) throws IOException {
        resp.setContentType("text/html;charset=UTF-8");
        PrintWriter out = resp.getWriter();

        out.println("<!DOCTYPE html><html><head><title>CampusTrack Web Portal</title>");
        out.println("<style>");
        out.println("body { font-family: 'Segoe UI', Arial, sans-serif; background-color: #f7fafc; margin: 0; padding: 20px; }");
        out.println(".container { max-width: 1000px; margin: 0 auto; background: white; border-radius: 8px; padding: 25px; box-shadow: 0 4px 6px rgba(0,0,0,0.1); }");
        out.println(".header { background: #1a365d; color: white; padding: 20px; border-radius: 6px; margin-bottom: 20px; }");
        out.println(".header h1 { margin: 0; font-size: 24px; }");
        out.println(".header p { margin: 5px 0 0 0; color: #cbd5e0; }");
        out.println(".filter-bar { display: flex; gap: 10px; margin-bottom: 20px; flex-wrap: wrap; }");
        out.println(".filter-bar a { text-decoration: none; padding: 8px 16px; background: #edf2f7; color: #2d3748; border-radius: 4px; font-weight: bold; }");
        out.println(".filter-bar a.active { background: #2b6cb0; color: white; }");
        out.println("table { width: 100%; border-collapse: collapse; margin-top: 15px; }");
        out.println("th, td { padding: 12px; text-align: left; border-bottom: 1px solid #e2e8f0; }");
        out.println("th { background-color: #edf2f7; color: #4a5568; }");
        out.println(".badge-lost { background: #fed7d7; color: #9b2c2c; padding: 3px 8px; border-radius: 12px; font-size: 11px; font-weight: bold; }");
        out.println(".badge-found { background: #c6f6d5; color: #22543d; padding: 3px 8px; border-radius: 12px; font-size: 11px; font-weight: bold; }");
        out.println(".report-box { background: #ebf8ff; padding: 20px; border-radius: 6px; margin-top: 30px; border: 1px solid #bee3f8; }");
        out.println("input, select, textarea { width: 100%; padding: 8px; margin: 6px 0; border: 1px solid #cbd5e0; border-radius: 4px; box-sizing: border-box; }");
        out.println("button { background: #2b6cb0; color: white; border: none; padding: 10px 20px; border-radius: 4px; font-weight: bold; cursor: pointer; }");
        out.println("button:hover { background: #2c5282; }");
        out.println("</style></head><body>");

        out.println("<div class='container'>");
        out.println("<div class='header'>");
        out.println("<h1>CampusTrack Web Portal</h1>");
        out.println("<p>Demonstrating Java Servlet Integration (HttpServlet doGet and doPost) &amp; Shared DAO Layer</p>");
        out.println("</div>");

        // Filter Bar
        out.println("<div class='filter-bar'>");
        out.println("<a href='items?type=ALL'" + (currentType == null || "ALL".equalsIgnoreCase(currentType) ? " class='active'" : "") + ">All Items</a>");
        out.println("<a href='items?type=LOST'" + ("LOST".equalsIgnoreCase(currentType) ? " class='active'" : "") + ">Lost Items</a>");
        out.println("<a href='items?type=FOUND'" + ("FOUND".equalsIgnoreCase(currentType) ? " class='active'" : "") + ">Found Items</a>");
        out.println("<a href='items?format=json' target='_blank'>View as JSON API</a>");
        out.println("</div>");

        // Table
        out.println("<table>");
        out.println("<thead><tr><th>ID</th><th>Type</th><th>Name</th><th>Category</th><th>Location</th><th>Status</th><th>Details</th></tr></thead><tbody>");
        for (Item item : items) {
            String badgeClass = "LOST".equalsIgnoreCase(item.getItemType()) ? "badge-lost" : "badge-found";
            out.printf("<tr><td>#%d</td><td><span class='%s'>%s</span></td><td><strong>%s</strong></td><td>%s</td><td>%s</td><td>%s</td><td>%s</td></tr>%n",
                    item.getItemId(), badgeClass, item.getItemType(),
                    escapeHtml(item.getName()), escapeHtml(item.getCategory()),
                    escapeHtml(item.getLocation()), item.getStatus().getDisplayLabel(),
                    escapeHtml(item.getDescription()));
        }
        if (items.isEmpty()) {
            out.println("<tr><td colspan='7' style='text-align:center;'>No campus items found matching criteria.</td></tr>");
        }
        out.println("</tbody></table>");

        // POST Form for reporting item via Web
        out.println("<div class='report-box'>");
        out.println("<h3>Report New Item via HTTP POST (Servlet Test Form)</h3>");
        out.println("<form method='POST' action='items'>");
        out.println("<label>Item Type:</label>");
        out.println("<select name='itemType'><option value='LOST'>Lost Item</option><option value='FOUND'>Found Item</option></select>");
        out.println("<label>Item Name:</label><input type='text' name='name' placeholder='e.g., iPhone 15 Pro, VIT ID Card, Watch' required>");
        out.println("<label>Category:</label>");
        out.println("<select name='category'>");
        out.println("<option value='Electronics'>Electronics</option><option value='ID Cards'>ID Cards</option><option value='Wallets'>Wallets</option><option value='Bags'>Bags</option><option value='Keys'>Keys</option><option value='Accessories'>Accessories</option><option value='Other'>Other</option>");
        out.println("</select>");
        out.println("<label>Campus Location:</label><input type='text' name='location' placeholder='e.g., SJT Lab 402, Library, Foodys' required>");
        out.println("<label>Description:</label><textarea name='description' rows='3' placeholder='Detailed description, colors, unique stickers or marks' required></textarea>");
        out.println("<label>Optional Contact or Custody Location:</label><input type='text' name='contactPhone' placeholder='Phone number or locker location'>");
        out.println("<button type='submit'>Submit Item via HTTP POST</button>");
        out.println("</form></div>");

        out.println("</div></body></html>");
    }

    private void renderJson(HttpServletResponse resp, List<Item> items) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        PrintWriter out = resp.getWriter();
        out.print("[");
        for (int i = 0; i < items.size(); i++) {
            Item item = items.get(i);
            out.printf("{\"itemId\":%d,\"type\":\"%s\",\"name\":\"%s\",\"category\":\"%s\",\"location\":\"%s\",\"status\":\"%s\"}",
                    item.getItemId(), item.getItemType(),
                    escapeJson(item.getName()), escapeJson(item.getCategory()),
                    escapeJson(item.getLocation()), item.getStatus().name());
            if (i < items.size() - 1) out.print(",");
        }
        out.print("]");
    }

    private void renderSuccess(HttpServletResponse resp, Item item, int newId) throws IOException {
        resp.setContentType("text/html;charset=UTF-8");
        PrintWriter out = resp.getWriter();
        out.println("<!DOCTYPE html><html><head><title>Success</title></head><body style='font-family:Arial;padding:30px;background:#f0fff4;'>");
        out.println("<div style='background:white;padding:25px;border-radius:8px;max-width:600px;margin:0 auto;border:1px solid #9ae6b4;'>");
        out.printf("<h2 style='color:#276749;'>Report Received Successfully via Servlet!</h2>");
        out.printf("<p>Item <strong>%s</strong> (Type: %s) registered with new ID <strong>#%d</strong>.</p>", escapeHtml(item.getName()), item.getItemType(), newId);
        out.println("<p><a href='items' style='display:inline-block;padding:8px 16px;background:#2b6cb0;color:white;text-decoration:none;border-radius:4px;'>Return to Catalog</a></p>");
        out.println("</div></body></html>");
    }

    private void renderError(HttpServletResponse resp, String message) throws IOException {
        resp.setContentType("text/html;charset=UTF-8");
        PrintWriter out = resp.getWriter();
        out.println("<!DOCTYPE html><html><head><title>Error</title></head><body style='font-family:Arial;padding:30px;background:#fff5f5;'>");
        out.println("<div style='background:white;padding:25px;border-radius:8px;max-width:600px;margin:0 auto;border:1px solid #feb2b2;'>");
        out.printf("<h2 style='color:#9b2c2c;'>Servlet Error</h2>");
        out.printf("<p>%s</p>", escapeHtml(message));
        out.println("<p><a href='items'>Back to Catalog</a></p>");
        out.println("</div></body></html>");
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private String escapeJson(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }
}
