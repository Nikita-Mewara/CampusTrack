package com.campustrack.io;

import com.campustrack.exception.CampusTrackException;
import com.campustrack.model.Item;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * ============================================================================
 * MANDATORY CONCEPT C: OBJECT SERIALIZATION & DESERIALIZATION
 * BackupService demonstrates saving complete live object graphs to disk
 * using ObjectOutputStream and restoring them using ObjectInputStream.
 * Resource streams are reliably managed with try-with-resources.
 * ============================================================================
 */
public class BackupService {

    public static final String DEFAULT_BACKUP_FILENAME = "campustrack_vault.ser";

    /**
     * OBJECT SERIALIZATION:
     * Writes an ArrayList of Item objects to a binary serialization file.
     */
    public static void saveBackup(List<Item> items, File targetFile) throws CampusTrackException {
        if (targetFile == null) {
            targetFile = new File(DEFAULT_BACKUP_FILENAME);
        }

        // Concept C: ObjectOutputStream with try-with-resources
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(targetFile))) {
            oos.writeInt(items.size());
            oos.writeObject(new ArrayList<>(items)); // Serialize collection
            oos.flush();
            ReportExporter.logAuditEvent("BACKUP_SERIALIZE", "Serialized " + items.size() + " objects to " + targetFile.getName());
        } catch (IOException e) {
            throw new CampusTrackException("Serialization error while saving backup: " + e.getMessage(), e);
        }
    }

    /**
     * OBJECT DESERIALIZATION:
     * Reads and restores an ArrayList of Item objects from a binary file.
     */
    @SuppressWarnings("unchecked")
    public static List<Item> loadBackup(File sourceFile) throws CampusTrackException {
        if (sourceFile == null || !sourceFile.exists()) {
            throw new CampusTrackException("Backup file not found: " + (sourceFile != null ? sourceFile.getAbsolutePath() : "null"));
        }

        // Concept C: ObjectInputStream with try-with-resources
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(sourceFile))) {
            int count = ois.readInt();
            Object obj = ois.readObject();

            if (obj instanceof List<?> rawList) {
                List<Item> restoredItems = new ArrayList<>();
                for (Object itemObj : rawList) {
                    if (itemObj instanceof Item item) {
                        restoredItems.add(item);
                    }
                }
                ReportExporter.logAuditEvent("BACKUP_DESERIALIZE", "Deserialized " + restoredItems.size() + " objects from " + sourceFile.getName());
                return restoredItems;
            } else {
                throw new CampusTrackException("Deserialized object format is invalid.");
            }

        } catch (IOException | ClassNotFoundException e) {
            throw new CampusTrackException("Deserialization error while restoring backup: " + e.getMessage(), e);
        }
    }
}
