package com.campustrack.io;

import com.campustrack.exception.CampusTrackException;
import com.campustrack.model.FoundItem;
import com.campustrack.model.Item;
import com.campustrack.model.LostItem;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * ============================================================================
 * MANDATORY CONCEPT C: FILE HANDLING (READING, WRITING, CSV & LOGGING)
 * Handles exporting campus items to standard CSV, reading and importing CSV,
 * and maintaining persistent audit trail log files.
 * Demonstrates try-with-resources and proper I/O stream management.
 * ============================================================================
 */
public class ReportExporter {

    private static final String AUDIT_LOG_FILE = "campustrack_audit.log";

    /**
     * FILE WRITING: Exports list of Items to formatted CSV file.
     */
    public static void exportItemsToCSV(List<Item> items, File targetFile) throws CampusTrackException {
        if (targetFile == null) {
            throw new IllegalArgumentException("Target CSV file cannot be null.");
        }

        // Concept C: Resource management using try-with-resources
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(targetFile))) {
            // Write CSV Header
            writer.write("Item ID,Type,Name,Category,Location,Date Time,Status,Specific Details,Description");
            writer.newLine();

            for (Item item : items) {
                String specificDetails = "";
                if (item instanceof LostItem lost) {
                    specificDetails = "Reward: Rs." + lost.getRewardOffered() + " | Contact: " + lost.getContactPhone();
                } else if (item instanceof FoundItem found) {
                    specificDetails = "Locker: " + found.getStorageLocation() + " | FoundBy: " + found.getFoundByName();
                }

                // Sanitize fields for CSV
                String line = String.format("%d,\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",\"%s\"",
                        item.getItemId(),
                        item.getItemType(),
                        escapeCsv(item.getName()),
                        escapeCsv(item.getCategory()),
                        escapeCsv(item.getLocation()),
                        escapeCsv(item.getDateTime()),
                        item.getStatus().name(),
                        escapeCsv(specificDetails),
                        escapeCsv(item.getDescription())
                );
                writer.write(line);
                writer.newLine();
            }

            logAuditEvent("EXPORT_CSV", "Exported " + items.size() + " items to " + targetFile.getName());

        } catch (IOException e) {
            throw new CampusTrackException("File I/O error while exporting CSV: " + e.getMessage(), e);
        }
    }

    /**
     * FILE READING: Reads inventory rows from a CSV file.
     */
    public static List<String[]> readCSVLines(File sourceFile) throws CampusTrackException {
        if (!sourceFile.exists()) {
            throw new CampusTrackException("Source CSV file does not exist: " + sourceFile.getAbsolutePath());
        }

        List<String[]> lines = new ArrayList<>();
        // Concept C: File reading using BufferedReader
        try (BufferedReader reader = new BufferedReader(new FileReader(sourceFile))) {
            String line;
            boolean isHeader = true;
            while ((line = reader.readLine()) != null) {
                if (isHeader) {
                    isHeader = false; // Skip CSV column headers
                    continue;
                }
                if (!line.trim().isEmpty()) {
                    lines.add(line.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)"));
                }
            }
            return lines;
        } catch (IOException e) {
            throw new CampusTrackException("Error reading CSV file: " + e.getMessage(), e);
        }
    }

    /**
     * FILE WRITING (APPEND): Writes continuous audit logs to campustrack_audit.log.
     */
    public static void logAuditEvent(String eventType, String details) {
        String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        String logEntry = String.format("[%s] [%s] %s%n", timestamp, eventType, details);

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(AUDIT_LOG_FILE, true))) {
            writer.write(logEntry);
        } catch (IOException e) {
            System.err.println("Audit log write failed: " + e.getMessage());
        }
    }

    private static String escapeCsv(String str) {
        if (str == null) return "";
        return str.replace("\"", "\"\"");
    }
}
