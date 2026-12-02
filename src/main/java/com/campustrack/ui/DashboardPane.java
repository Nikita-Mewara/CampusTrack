package com.campustrack.ui;

import com.campustrack.dao.ClaimDAO;
import com.campustrack.dao.DatabaseManager;
import com.campustrack.dao.ItemDAO;
import com.campustrack.dao.UserDAO;
import com.campustrack.exception.CampusTrackException;
import com.campustrack.io.BackupService;
import com.campustrack.io.ReportExporter;
import com.campustrack.model.Admin;
import com.campustrack.model.Claim;
import com.campustrack.model.FoundItem;
import com.campustrack.model.Item;
import com.campustrack.model.ItemStatus;
import com.campustrack.model.LostItem;
import com.campustrack.model.MatchResult;
import com.campustrack.model.Notification;
import com.campustrack.model.SecurityOfficer;
import com.campustrack.model.Student;
import com.campustrack.model.User;
import com.campustrack.service.BackgroundMatchTask;
import com.campustrack.service.ClaimManager;
import com.campustrack.service.NotificationService;

import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Optional;

/**
 * ============================================================================
 * MANDATORY CONCEPT E: JAVAFX GRAPHICAL USER INTERFACE
 * MANDATORY CONCEPT B: COLLECTIONS (ObservableList, TableView)
 * MANDATORY CONCEPT D: MULTITHREADING INTEGRATION (BackgroundMatchTask)
 * MANDATORY CONCEPT C: FILE HANDLING & SERIALIZATION CONTROLS
 *
 * Full-featured dashboard providing role-based lost/found management,
 * background matching engine, claim verification, and data center tools.
 * ============================================================================
 */
public class DashboardPane extends BorderPane {

    private final Stage primaryStage;
    private User currentUser;
    private final ItemDAO itemDAO;
    private final ClaimDAO claimDAO;
    private final ClaimManager claimManager;

    private final ObservableList<Item> itemTableData = FXCollections.observableArrayList();
    private final ObservableList<MatchResult> matchTableData = FXCollections.observableArrayList();
    private final ObservableList<Claim> claimTableData = FXCollections.observableArrayList();

    private TableView<Item> itemTableView;
    private TableView<MatchResult> matchTableView;
    private TableView<Claim> claimTableView;
    private TextArea auditLogArea;

    private Label statusLabel;
    private ProgressBar progressBar;
    private TabPane mainTabPane;
    private Button notificationBtn;

    public DashboardPane(Stage primaryStage, User currentUser) {
        this.primaryStage = primaryStage;
        this.currentUser = currentUser;
        this.itemDAO = new ItemDAO();
        this.claimDAO = new ClaimDAO();
        this.claimManager = new ClaimManager();

        initUI();
        refreshAllData();
    }

    private void initUI() {
        setTop(createHeader());
        mainTabPane = createMainTabPane();
        setCenter(mainTabPane);
        setBottom(createFooter());
    }

    // =========================================================================
    // ROLE-BASED ACCESS CONTROL (RBAC)
    // Visibility of tabs and actions is driven entirely by currentUser.getRole().
    // =========================================================================
    private boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(currentUser.getRole());
    }

    private boolean isSecurity() {
        return "SECURITY".equalsIgnoreCase(currentUser.getRole());
    }

    private boolean isStudent() {
        return "STUDENT".equalsIgnoreCase(currentUser.getRole());
    }

    // Security verifies claims on the ground; Admin has oversight of everything.
    private boolean canManageClaims() {
        return isSecurity() || isAdmin();
    }

    // Running the matching engine is a Security/Admin operational task.
    private boolean canRunMatching() {
        return isSecurity() || isAdmin();
    }

    // Deleting records permanently is restricted from Students.
    private boolean canDeleteItems() {
        return isSecurity() || isAdmin();
    }

    // CSV export/import, backups and the raw audit log are Admin-only tools.
    private boolean canAccessDataCenter() {
        return isAdmin();
    }

    // Only the person who originally reported an item may attach/replace its photo.
    private boolean canAttachPhoto(Item item) {
        return item != null && item.getUserId() == currentUser.getUserId();
    }

    // =========================================================================
    // PHOTO UPLOAD & VIEWING (Item Reports, Found Items, Claim Verification)
    // =========================================================================

    /**
     * Opens a file picker for an image and copies it into a local photos/<subFolder>
     * directory with a unique name. Returns the stored path, or null if cancelled/failed.
     */
    private String promptAndCopyImage(String subFolder, String baseName) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Select Photo");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                "Image Files", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp"));
        File selected = fc.showOpenDialog(primaryStage);
        if (selected == null) {
            return null;
        }

        try {
            File destDir = new File("photos" + File.separator + subFolder);
            if (!destDir.exists()) {
                destDir.mkdirs();
            }
            String ext = "";
            int dot = selected.getName().lastIndexOf('.');
            if (dot >= 0) {
                ext = selected.getName().substring(dot);
            }
            File destFile = new File(destDir, baseName + "_" + System.currentTimeMillis() + ext);
            Files.copy(selected.toPath(), destFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return destFile.getPath();
        } catch (IOException e) {
            showAlert(Alert.AlertType.ERROR, "Photo Upload Failed", "Could not save the selected photo: " + e.getMessage());
            return null;
        }
    }

    /** Opens a popup window showing the photo at the given path, or an info alert if none exists. */
    private void showImagePopup(String imagePath, String title) {
        if (imagePath == null || imagePath.isBlank()) {
            showAlert(Alert.AlertType.INFORMATION, "No Photo Attached", "No photo has been uploaded for this record.");
            return;
        }
        File imgFile = new File(imagePath);
        if (!imgFile.exists()) {
            showAlert(Alert.AlertType.WARNING, "Photo Missing", "The attached photo file could not be found on disk:\n" + imagePath);
            return;
        }

        ImageView imageView = new ImageView(new Image(imgFile.toURI().toString()));
        imageView.setPreserveRatio(true);
        imageView.setFitWidth(480);
        imageView.setFitHeight(480);

        VBox root = new VBox(imageView);
        root.setPadding(new Insets(12));
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-background-color: white;");

        Stage popup = new Stage();
        popup.setTitle(title);
        popup.setScene(new Scene(root));
        popup.show();
    }

    // =========================================================================
    // NOTIFICATIONS (Matches Found, Claim Submitted, Claim Approved/Rejected)
    // =========================================================================

    /** Refreshes the bell button's text/style to reflect currentUser's unread count. */
    private void updateNotificationBadge() {
        if (notificationBtn == null) {
            return;
        }
        long unread = NotificationService.getUnreadCountFor(currentUser);
        if (unread > 0) {
            notificationBtn.setText("🔔 Notifications (" + unread + ")");
            notificationBtn.setStyle("-fx-background-color: #e53e3e; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 14px; -fx-padding: 4px 12px;");
        } else {
            notificationBtn.setText("🔔 Notifications");
            notificationBtn.setStyle("");
        }
    }

    private String formatNotificationType(String type) {
        return switch (type) {
            case "MATCH" -> "POTENTIAL MATCH FOUND";
            case "CLAIM_SUBMITTED" -> "NEW CLAIM SUBMITTED";
            case "CLAIM_APPROVED" -> "CLAIM APPROVED";
            case "CLAIM_REJECTED" -> "CLAIM REJECTED";
            default -> type;
        };
    }

    /** Shows the current user's notifications in a popup; each one can jump straight to the related record. */
    private void showNotificationsPanel() {
        List<Notification> list = NotificationService.getNotificationsFor(currentUser);

        VBox root = new VBox(8);
        root.setPadding(new Insets(12));
        root.setPrefWidth(420);

        Stage popup = new Stage();
        popup.setTitle("Notifications");

        if (list.isEmpty()) {
            root.getChildren().add(new Label("You have no notifications yet."));
        } else {
            for (Notification n : list) {
                VBox card = new VBox(4);
                card.setPadding(new Insets(8));
                card.setStyle("-fx-background-color: " + (n.isRead() ? "#f7fafc" : "#ebf8ff")
                        + "; -fx-background-radius: 6px; -fx-border-color: #e2e8f0; -fx-border-radius: 6px;");

                Label typeLabel = new Label(formatNotificationType(n.getType()));
                typeLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 11px; -fx-text-fill: #2b6cb0;");

                Label msgLabel = new Label(n.getMessage());
                msgLabel.setWrapText(true);
                msgLabel.setMaxWidth(380);

                Label timeLabel = new Label(n.getTimestamp());
                timeLabel.setStyle("-fx-font-size: 10px; -fx-text-fill: #a0aec0;");

                Region rowSpacer = new Region();
                HBox.setHgrow(rowSpacer, Priority.ALWAYS);

                Button viewBtn = new Button("View");
                viewBtn.setOnAction(e -> {
                    NotificationService.markAsRead(n.getNotificationId());
                    popup.close();
                    navigateToNotification(n);
                    updateNotificationBadge();
                });

                HBox bottomRow = new HBox(10, timeLabel, rowSpacer, viewBtn);
                bottomRow.setAlignment(Pos.CENTER_LEFT);

                card.getChildren().addAll(typeLabel, msgLabel, bottomRow);
                root.getChildren().add(card);
            }

            Button markAllBtn = new Button("Mark All as Read");
            markAllBtn.setOnAction(e -> {
                NotificationService.markAllAsReadFor(currentUser);
                updateNotificationBadge();
                popup.close();
            });
            root.getChildren().add(markAllBtn);
        }

        ScrollPane scroll = new ScrollPane(root);
        scroll.setFitToWidth(true);
        scroll.setPrefHeight(420);

        popup.setScene(new Scene(scroll));
        popup.show();
    }

    /** Jumps the dashboard to the tab/row the notification is about. */
    private void navigateToNotification(Notification n) {
        switch (n.getType()) {
            case "MATCH", "CLAIM_APPROVED", "CLAIM_REJECTED" -> {
                selectTabByTitle("Campus Inventory");
                if (n.getRelatedItemId() != null) {
                    selectItemInTable(n.getRelatedItemId());
                }
            }
            case "CLAIM_SUBMITTED" -> {
                selectTabByTitle("Claim Verification");
                if (n.getRelatedClaimId() != null) {
                    selectClaimInTable(n.getRelatedClaimId());
                }
            }
            default -> { }
        }
    }

    private void selectTabByTitle(String title) {
        if (mainTabPane == null) {
            return;
        }
        for (Tab t : mainTabPane.getTabs()) {
            if (title.equals(t.getText())) {
                mainTabPane.getSelectionModel().select(t);
                return;
            }
        }
    }

    private void selectItemInTable(int itemId) {
        if (itemTableView == null) {
            return;
        }
        for (Item it : itemTableData) {
            if (it.getItemId() == itemId) {
                itemTableView.getSelectionModel().select(it);
                itemTableView.scrollTo(it);
                break;
            }
        }
    }

    private void selectClaimInTable(int claimId) {
        if (claimTableView == null) {
            return; // Claim Verification tab isn't rendered for this role
        }
        for (Claim c : claimTableData) {
            if (c.getClaimId() == claimId) {
                claimTableView.getSelectionModel().select(c);
                claimTableView.scrollTo(c);
                break;
            }
        }
    }

    private VBox createHeader() {
        VBox header = new VBox(8);
        header.getStyleClass().add("header-banner");

        HBox topRow = new HBox(15);
        topRow.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("CampusTrack: ");
        title.getStyleClass().add("header-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Active DB Indicator (Concept E)
        String dbInfo = DatabaseManager.getInstance().getActiveDatabaseType();
        Label dbBadge = new Label("DB: " + dbInfo);
        dbBadge.setStyle("-fx-background-color: #2c5282; -fx-text-fill: #90cdf4; -fx-padding: 4px 10px; -fx-background-radius: 12px; -fx-font-size: 11px;");

        // User Profile Pill (Concept A: Polymorphic user role)
        Label userPill = new Label("Logged in as: " + currentUser.getName() + " (" + currentUser.getRole() + ")");
        userPill.setStyle("-fx-background-color: #ffffff; -fx-text-fill: #1a365d; -fx-padding: 4px 12px; -fx-background-radius: 12px; -fx-font-weight: bold;");

        notificationBtn = new Button("🔔 Notifications");
        notificationBtn.getStyleClass().add("btn-secondary");
        notificationBtn.setOnAction(e -> showNotificationsPanel());
        updateNotificationBadge();

        Button switchUserBtn = new Button("Switch Role");
        switchUserBtn.getStyleClass().add("btn-secondary");
        switchUserBtn.setOnAction(e -> promptSwitchUser());

        topRow.getChildren().addAll(title, spacer, dbBadge, notificationBtn, userPill, switchUserBtn);

        Label subtitle = new Label("Lost Item and Anti-Theft Management");
        subtitle.getStyleClass().add("header-subtitle");

        header.getChildren().addAll(topRow, subtitle);
        return header;
    }

    private TabPane createMainTabPane() {
        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        tabPane.getTabs().add(createInventoryTab());
        if (canRunMatching()) {
            tabPane.getTabs().add(createMatchingTab());
        }
        if (canManageClaims()) {
            tabPane.getTabs().add(createClaimsTab());
        }
        if (canAccessDataCenter()) {
            tabPane.getTabs().add(createDataCenterTab());
        }

        return tabPane;
    }

    // =========================================================================
    // TAB 1: INVENTORY (TableView, Filters, Reporting Dialogs)
    // =========================================================================
    private Tab createInventoryTab() {
        Tab tab = new Tab("Campus Inventory");
        VBox root = new VBox(12);
        root.setPadding(new Insets(15));

        // Filter and Search Bar
        HBox filterBar = new HBox(10);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        TextField searchField = new TextField();
        searchField.setPromptText("Search item by name, location, keyword...");
        searchField.setPrefWidth(260);

        ComboBox<String> typeFilter = new ComboBox<>();
        typeFilter.getItems().addAll("All Types", "Lost Items", "Found Items");
        typeFilter.setValue("All Types");

        ComboBox<String> categoryFilter = new ComboBox<>();
        categoryFilter.getItems().addAll("All Categories", "Electronics", "ID Cards", "Wallets", "Bags", "Keys", "Accessories", "Other");
        categoryFilter.setValue("All Categories");

        Button searchBtn = new Button("Search");
        searchBtn.getStyleClass().add("btn-primary");
        searchBtn.setOnAction(e -> applyItemFilter(searchField.getText(), typeFilter.getValue(), categoryFilter.getValue()));

        Button resetBtn = new Button("Reset");
        resetBtn.setOnAction(e -> {
            searchField.clear();
            typeFilter.setValue("All Types");
            categoryFilter.setValue("All Categories");
            refreshAllData();
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button reportLostBtn = new Button("+ Report Lost Item");
        reportLostBtn.getStyleClass().add("btn-danger");
        reportLostBtn.setOnAction(e -> showReportItemDialog("LOST"));

        Button registerFoundBtn = new Button("+ Register Found Item");
        registerFoundBtn.getStyleClass().add("btn-success");
        registerFoundBtn.setOnAction(e -> showReportItemDialog("FOUND"));

        filterBar.getChildren().addAll(new Label("Filter:"), searchField, typeFilter, categoryFilter, searchBtn, resetBtn, spacer, reportLostBtn, registerFoundBtn);

        // TableView (Concept B & E)
        itemTableView = new TableView<>(itemTableData);
        itemTableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<Item, Number> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(cell -> new SimpleIntegerProperty(cell.getValue().getItemId()));
        colId.setMaxWidth(60);
        colId.setMinWidth(50);

        TableColumn<Item, String> colType = new TableColumn<>("Type");
        colType.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getItemType()));
        colType.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String type, boolean empty) {
                super.updateItem(type, empty);
                if (empty || type == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    Label badge = new Label(type);
                    badge.getStyleClass().add("LOST".equalsIgnoreCase(type) ? "badge-lost" : "badge-found");
                    setGraphic(badge);
                    setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
                }
            }
        });
        colType.setMaxWidth(90);

        TableColumn<Item, String> colName = new TableColumn<>("Item Name");
        colName.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getName()));

        TableColumn<Item, String> colCategory = new TableColumn<>("Category");
        colCategory.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getCategory()));
        colCategory.setMaxWidth(130);

        TableColumn<Item, String> colLocation = new TableColumn<>("Campus Location");
        colLocation.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getLocation()));

        TableColumn<Item, String> colDateTime = new TableColumn<>("Date / Time");
        colDateTime.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getDateTime()));
        colDateTime.setMaxWidth(140);

        TableColumn<Item, String> colStatus = new TableColumn<>("Status");
        colStatus.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getStatus().getDisplayLabel()));
        colStatus.setMaxWidth(150);

        TableColumn<Item, String> colPhoto = new TableColumn<>("Photo");
        colPhoto.setCellValueFactory(cell -> new SimpleStringProperty(
                (cell.getValue().getImagePath() != null && !cell.getValue().getImagePath().isBlank()) ? "Yes" : "No"));
        colPhoto.setMaxWidth(70);

        itemTableView.getColumns().addAll(colId, colType, colName, colCategory, colLocation, colDateTime, colStatus, colPhoto);

        // Actions Row below Table
        HBox actionsRow = new HBox(10);
        actionsRow.setAlignment(Pos.CENTER_LEFT);

        Button viewDetailsBtn = new Button("View Full Details (Polymorphism)");
        viewDetailsBtn.setOnAction(e -> showItemDetails(itemTableView.getSelectionModel().getSelectedItem()));

        Button viewPhotoBtn = new Button("View Photo");
        viewPhotoBtn.setOnAction(e -> {
            Item selected = itemTableView.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showAlert(Alert.AlertType.WARNING, "No Selection", "Please select an item from the table first.");
                return;
            }
            showImagePopup(selected.getImagePath(), selected.getName() + " - Photo");
        });

        Button attachPhotoBtn = new Button("Attach/Change Photo");
        attachPhotoBtn.setDisable(true); // enabled only when the selected item belongs to currentUser
        attachPhotoBtn.setOnAction(e -> {
            Item selected = itemTableView.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showAlert(Alert.AlertType.WARNING, "No Selection", "Please select an item from the table first.");
                return;
            }
            if (!canAttachPhoto(selected)) {
                showAlert(Alert.AlertType.WARNING, "Not Allowed", "Only the person who originally reported this item can attach or change its photo.");
                return;
            }
            String path = promptAndCopyImage("items", selected.getItemType().toLowerCase() + "_" + selected.getItemId());
            if (path == null) {
                return; // user cancelled the file picker
            }
            try {
                itemDAO.updateItemImagePath(selected.getItemId(), path);
                ReportExporter.logAuditEvent("ITEM_PHOTO_UPDATED", "Photo attached to item #" + selected.getItemId() + " (" + selected.getName() + ")");
                refreshAllData();
                showAlert(Alert.AlertType.INFORMATION, "Photo Saved", "Photo attached to item #" + selected.getItemId() + ".");
            } catch (CampusTrackException ex) {
                showAlert(Alert.AlertType.ERROR, "Photo Save Failed", ex.getMessage());
            }
        });
        itemTableView.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldSel, newSel) -> attachPhotoBtn.setDisable(!canAttachPhoto(newSel)));

        Button claimBtn = new Button("Submit Ownership Claim");
        claimBtn.getStyleClass().add("btn-primary");
        claimBtn.setOnAction(e -> showClaimSubmissionDialog(itemTableView.getSelectionModel().getSelectedItem()));

        Button deleteBtn = new Button("Delete Item");
        deleteBtn.getStyleClass().add("btn-secondary");
        deleteBtn.setOnAction(e -> deleteSelectedItem(itemTableView.getSelectionModel().getSelectedItem()));
        deleteBtn.setVisible(canDeleteItems());
        deleteBtn.setManaged(canDeleteItems());

        actionsRow.getChildren().addAll(viewDetailsBtn, viewPhotoBtn, attachPhotoBtn, claimBtn, deleteBtn);

        root.getChildren().addAll(filterBar, itemTableView, actionsRow);
        VBox.setVgrow(itemTableView, Priority.ALWAYS);
        tab.setContent(root);
        return tab;
    }

    // =========================================================================
    // TAB 2: INTELLIGENT MATCHING ENGINE (Multithreaded Background Task)
    // =========================================================================
    private Tab createMatchingTab() {
        Tab tab = new Tab("Matching Engine");
        VBox root = new VBox(12);
        root.setPadding(new Insets(15));

        HBox controls = new HBox(12);
        controls.setAlignment(Pos.CENTER_LEFT);

        Button runMatchBtn = new Button("⚡ Run Background Similarity Matching");
        runMatchBtn.getStyleClass().add("btn-primary");
        runMatchBtn.setOnAction(e -> executeBackgroundMatching(runMatchBtn));

        Label infoLabel = new Label("Calculates Levenshtein distance on separate worker thread without freezing UI.");
        infoLabel.setStyle("-fx-text-fill: #718096; -fx-font-style: italic;");

        controls.getChildren().addAll(runMatchBtn, infoLabel);

        // Match Results TableView
        matchTableView = new TableView<>(matchTableData);
        matchTableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<MatchResult, Number> colScore = new TableColumn<>("Match Score");
        colScore.setCellValueFactory(cell -> new SimpleDoubleProperty(cell.getValue().getMatchScore()));
        colScore.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Number score, boolean empty) {
                super.updateItem(score, empty);
                if (empty || score == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    double val = score.doubleValue();
                    Label badge = new Label(String.format("%.1f%%", val));
                    if (val >= 70.0) {
                        badge.setStyle("-fx-background-color: #c6f6d5; -fx-text-fill: #22543d; -fx-font-weight: bold; -fx-padding: 3px 8px; -fx-background-radius: 10px;");
                    } else if (val >= 45.0) {
                        badge.setStyle("-fx-background-color: #feebc8; -fx-text-fill: #7b341e; -fx-font-weight: bold; -fx-padding: 3px 8px; -fx-background-radius: 10px;");
                    } else {
                        badge.setStyle("-fx-background-color: #edf2f7; -fx-text-fill: #4a5568; -fx-font-weight: bold; -fx-padding: 3px 8px; -fx-background-radius: 10px;");
                    }
                    setGraphic(badge);
                    setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
                }
            }
        });
        colScore.setMaxWidth(110);

        TableColumn<MatchResult, String> colLostItem = new TableColumn<>("Reported Lost Item");
        colLostItem.setCellValueFactory(cell -> new SimpleStringProperty(
                "#" + cell.getValue().getLostItem().getItemId() + " - " + cell.getValue().getLostItem().getName() + " (" + cell.getValue().getLostItem().getLocation() + ")"
        ));

        TableColumn<MatchResult, String> colFoundItem = new TableColumn<>("Discovered Found Item");
        colFoundItem.setCellValueFactory(cell -> new SimpleStringProperty(
                "#" + cell.getValue().getFoundItem().getItemId() + " - " + cell.getValue().getFoundItem().getName() + " (" + cell.getValue().getFoundItem().getLocation() + ")"
        ));

        matchTableView.getColumns().addAll(colScore, colLostItem, colFoundItem);

        root.getChildren().addAll(controls, matchTableView);
        VBox.setVgrow(matchTableView, Priority.ALWAYS);
        tab.setContent(root);
        return tab;
    }

    // =========================================================================
    // TAB 3: CLAIMS & VERIFICATION (Anti-Theft)
    // =========================================================================
    private Tab createClaimsTab() {
        Tab tab = new Tab("Claim Verification");
        VBox root = new VBox(12);
        root.setPadding(new Insets(15));

        HBox controls = new HBox(12);
        controls.setAlignment(Pos.CENTER_LEFT);

        Button refreshClaimsBtn = new Button("Refresh Claims");
        refreshClaimsBtn.setOnAction(e -> refreshClaimsData());

        Button approveBtn = new Button("Approve & Mark Returned");
        approveBtn.getStyleClass().add("btn-success");
        approveBtn.setOnAction(e -> processClaimApproval(claimTableView.getSelectionModel().getSelectedItem(), true));

        Button rejectBtn = new Button("Reject Claim");
        rejectBtn.getStyleClass().add("btn-danger");
        rejectBtn.setOnAction(e -> processClaimApproval(claimTableView.getSelectionModel().getSelectedItem(), false));

        Button viewProofPhotoBtn = new Button("View Proof Photo");
        viewProofPhotoBtn.setOnAction(e -> {
            Claim selected = claimTableView.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a claim from the table.");
                return;
            }
            showImagePopup(selected.getProofPhotoPath(), "Claim #" + selected.getClaimId() + " - Proof Photo");
        });

        controls.getChildren().addAll(refreshClaimsBtn, approveBtn, rejectBtn, viewProofPhotoBtn);

        claimTableView = new TableView<>(claimTableData);
        claimTableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<Claim, Number> colClaimId = new TableColumn<>("Claim ID");
        colClaimId.setCellValueFactory(cell -> new SimpleIntegerProperty(cell.getValue().getClaimId()));
        colClaimId.setMaxWidth(80);

        TableColumn<Claim, String> colItem = new TableColumn<>("Target Item");
        colItem.setCellValueFactory(cell -> new SimpleStringProperty(
                "Item #" + cell.getValue().getItemId() + " (" + (cell.getValue().getItemName() != null ? cell.getValue().getItemName() : "Item") + ")"
        ));

        TableColumn<Claim, String> colUser = new TableColumn<>("Claimant");
        colUser.setCellValueFactory(cell -> new SimpleStringProperty(
                "User #" + cell.getValue().getUserId() + " (" + (cell.getValue().getUserName() != null ? cell.getValue().getUserName() : "Student") + ")"
        ));

        TableColumn<Claim, String> colProof = new TableColumn<>("Ownership Proof Provided");
        colProof.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getProofDetails()));

        TableColumn<Claim, String> colStatus = new TableColumn<>("Status");
        colStatus.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getStatus()));
        colStatus.setMaxWidth(110);

        TableColumn<Claim, String> colPhoto = new TableColumn<>("Photo");
        colPhoto.setCellValueFactory(cell -> new SimpleStringProperty(
                (cell.getValue().getProofPhotoPath() != null && !cell.getValue().getProofPhotoPath().isBlank()) ? "Yes" : "No"));
        colPhoto.setMaxWidth(70);

        claimTableView.getColumns().addAll(colClaimId, colItem, colUser, colProof, colPhoto, colStatus);

        root.getChildren().addAll(controls, claimTableView);
        VBox.setVgrow(claimTableView, Priority.ALWAYS);
        tab.setContent(root);
        return tab;
    }

    // =========================================================================
    // TAB 4: DATA CENTER (CSV Export/Read, Object Serialization & Deserialization)
    // =========================================================================
    private Tab createDataCenterTab() {
        Tab tab = new Tab("Reports & Backups");
        VBox root = new VBox(15);
        root.setPadding(new Insets(15));

        // Group 1: File Handling & CSV Operations (Concept C)
        VBox csvCard = new VBox(10);
        csvCard.getStyleClass().add("card-pane");
        Label csvTitle = new Label("CSV Export & Import");
        csvTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: #2b6cb0;");

        HBox csvButtons = new HBox(12);
        Button exportCsvBtn = new Button("Export Inventory to CSV File");
        exportCsvBtn.getStyleClass().add("btn-primary");
        exportCsvBtn.setOnAction(e -> handleExportCSV());

        Button readCsvBtn = new Button("Read & Inspect CSV File");
        readCsvBtn.setOnAction(e -> handleReadCSV());

        csvButtons.getChildren().addAll(exportCsvBtn, readCsvBtn);
        csvCard.getChildren().addAll(csvTitle, new Label("Exports the complete current inventory to a CSV file you can open in Excel or Google Sheets."), csvButtons);

        // Group 2: Backup & Restore (Concept C)
        VBox serCard = new VBox(10);
        serCard.getStyleClass().add("card-pane");
        Label serTitle = new Label("Backup & Restore");
        serTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: #276749;");

        HBox serButtons = new HBox(12);
        Button saveSerBtn = new Button("Save Backup");
        saveSerBtn.getStyleClass().add("btn-success");
        saveSerBtn.setOnAction(e -> handleSerializeBackup());

        Button loadSerBtn = new Button("Restore Backup");
        loadSerBtn.setOnAction(e -> handleDeserializeBackup());

        serButtons.getChildren().addAll(saveSerBtn, loadSerBtn);
        serCard.getChildren().addAll(serTitle, new Label("Creates a full backup of the current inventory data, and restores it back into the app when needed."), serButtons);

        // Group 3: Live Audit Trail Log (Concept C)
        VBox logCard = new VBox(8);
        logCard.getStyleClass().add("card-pane");
        Label logTitle = new Label("System Audit Log (campustrack_audit.log)");
        logTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");

        auditLogArea = new TextArea();
        auditLogArea.setEditable(false);
        auditLogArea.setPrefRowCount(8);
        auditLogArea.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 11px;");

        Button refreshLogsBtn = new Button("Refresh Logs");
        refreshLogsBtn.setOnAction(e -> loadAuditLogs());

        logCard.getChildren().addAll(logTitle, auditLogArea, refreshLogsBtn);
        VBox.setVgrow(logCard, Priority.ALWAYS);

        root.getChildren().addAll(csvCard, serCard, logCard);
        tab.setContent(root);
        return tab;
    }

    private HBox createFooter() {
        HBox footer = new HBox(15);
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.setPadding(new Insets(8, 15, 8, 15));
        footer.setStyle("-fx-background-color: #edf2f7; -fx-border-color: #cbd5e0; -fx-border-width: 1px 0 0 0;");

        statusLabel = new Label("Ready");
        statusLabel.setStyle("-fx-text-fill: #4a5568; -fx-font-weight: 500;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        progressBar = new ProgressBar(0);
        progressBar.setPrefWidth(180);
        progressBar.setVisible(false);

        footer.getChildren().addAll(statusLabel, spacer, progressBar);
        return footer;
    }

    // =========================================================================
    // BUSINESS LOGIC & EVENT HANDLERS
    // =========================================================================

    public void refreshAllData() {
        try {
            List<Item> items = itemDAO.getAllItems();
            itemTableData.setAll(items);
            statusLabel.setText("Loaded " + items.size() + " items from " + DatabaseManager.getInstance().getActiveDatabaseType());
        } catch (CampusTrackException e) {
            showAlert(Alert.AlertType.ERROR, "Database Query Error", e.getMessage());
        }
        refreshClaimsData();
        loadAuditLogs();
        updateNotificationBadge();
    }

    private void refreshClaimsData() {
        try {
            List<Claim> claims = claimDAO.getAllClaims();
            claimTableData.setAll(claims);
        } catch (CampusTrackException e) {
            System.err.println("Failed to refresh claims: " + e.getMessage());
        }
    }

    private void loadAuditLogs() {
        if (auditLogArea == null) {
            return; // Data Center tab isn't rendered for this role.
        }
        try {
            if (Files.exists(Paths.get("campustrack_audit.log"))) {
                String content = Files.readString(Paths.get("campustrack_audit.log"));
                auditLogArea.setText(content);
                auditLogArea.positionCaret(content.length());
            } else {
                auditLogArea.setText("[System] No audit events recorded yet.");
            }
        } catch (IOException ignored) {}
    }

    private void applyItemFilter(String keyword, String type, String category) {
        try {
            List<Item> items;
            if (keyword != null && !keyword.trim().isEmpty()) {
                items = itemDAO.searchItems(keyword.trim());
            } else if (!"All Categories".equalsIgnoreCase(category)) {
                items = itemDAO.getItemsByCategory(category);
            } else if ("Lost Items".equalsIgnoreCase(type)) {
                items = itemDAO.getItemsByType("LOST");
            } else if ("Found Items".equalsIgnoreCase(type)) {
                items = itemDAO.getItemsByType("FOUND");
            } else {
                items = itemDAO.getAllItems();
            }
            itemTableData.setAll(items);
            statusLabel.setText("Displaying " + items.size() + " filtered items.");
        } catch (CampusTrackException e) {
            showAlert(Alert.AlertType.ERROR, "Filter Error", e.getMessage());
        }
    }

    // Concept D: Execute background matching task
    private void executeBackgroundMatching(Button triggerBtn) {
        triggerBtn.setDisable(true);
        progressBar.setVisible(true);

        BackgroundMatchTask task = new BackgroundMatchTask(
                results -> {
                    matchTableData.setAll(results);
                    progressBar.setVisible(false);
                    triggerBtn.setDisable(false);
                    statusLabel.setText("Match scan complete. " + results.size() + " potential match(es) identified.");
                    updateNotificationBadge();
                    showAlert(Alert.AlertType.INFORMATION, "Matching Complete",
                            "Background similarity matching engine completed successfully.\nFound " + results.size() + " potential matches across items.");
                },
                error -> {
                    progressBar.setVisible(false);
                    triggerBtn.setDisable(false);
                    statusLabel.setText("Background matching failed: " + error.getMessage());
                    showAlert(Alert.AlertType.ERROR, "Matching Error", error.getMessage());
                }
        );

        progressBar.progressProperty().bind(task.progressProperty());
        statusLabel.textProperty().bind(task.messageProperty());

        Thread thread = new Thread(task, "CampusTrack-Matching-Worker");
        thread.setDaemon(true);
        thread.start();
    }

    // Concept A: Polymorphic details dialog
    private void showItemDetails(Item item) {
        if (item == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select an item from the table first.");
            return;
        }

        // Polymorphism: Calling item.displayDetails() invokes LostItem or FoundItem specific implementation
        String details = item.displayDetails();

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Item Specification (Polymorphic Details)");
        alert.setHeaderText(item.getName() + " [" + item.getItemType() + "]");
        alert.setContentText(details);
        alert.showAndWait();
    }

    // Concept B & E: Report Item dialog with validation
    private void showReportItemDialog(String itemType) {
        Dialog<Item> dialog = new Dialog<>();
        dialog.setTitle("Report " + ("LOST".equals(itemType) ? "Lost Item" : "Found Item"));
        dialog.setHeaderText("Enter details for " + itemType + " item registration");

        ButtonType submitBtnType = new ButtonType("Submit Report", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(submitBtnType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField nameField = new TextField();
        nameField.setPromptText("e.g. Titan Watch, MacBook Air");

        ComboBox<String> catBox = new ComboBox<>();
        catBox.getItems().addAll("Electronics", "ID Cards", "Wallets", "Bags", "Keys", "Accessories", "Other");
        catBox.setValue("Electronics");

        TextField locationField = new TextField();
        locationField.setPromptText("e.g. SJT 4th floor, Library Desk");

        TextArea descArea = new TextArea();
        descArea.setPromptText("Colors, unique stickers, condition, marks...");
        descArea.setPrefRowCount(3);

        TextField extraField = new TextField();
        Label extraLabel = new Label("LOST".equals(itemType) ? "Reward Amount (Rs):" : "Storage Location / Desk:");
        extraField.setPromptText("LOST".equals(itemType) ? "e.g. 500" : "e.g. Security Locker #2");

        ImageView photoPreview = new ImageView();
        photoPreview.setFitWidth(100);
        photoPreview.setFitHeight(100);
        photoPreview.setPreserveRatio(true);
        photoPreview.setStyle("-fx-border-color: #cbd5e0; -fx-border-width: 1px;");

        String[] photoPathHolder = new String[1];
        Button attachPhotoBtn = new Button("Attach Photo (Optional)");
        attachPhotoBtn.setOnAction(e -> {
            String path = promptAndCopyImage("items", itemType.toLowerCase());
            if (path != null) {
                photoPathHolder[0] = path;
                photoPreview.setImage(new Image(new File(path).toURI().toString()));
            }
        });
        HBox photoRow = new HBox(10, attachPhotoBtn, photoPreview);
        photoRow.setAlignment(Pos.CENTER_LEFT);

        grid.add(new Label("Item Name:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Category:"), 0, 1);
        grid.add(catBox, 1, 1);
        grid.add(new Label("Location:"), 0, 2);
        grid.add(locationField, 1, 2);
        grid.add(new Label("Description:"), 0, 3);
        grid.add(descArea, 1, 3);
        grid.add(extraLabel, 0, 4);
        grid.add(extraField, 1, 4);
        grid.add(new Label("Photo:"), 0, 5);
        grid.add(photoRow, 1, 5);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == submitBtnType) {
                String dt = new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date());
                try {
                    Item created;
                    if ("LOST".equals(itemType)) {
                        double rew = 0.0;
                        try { rew = Double.parseDouble(extraField.getText().trim()); } catch (Exception ignored) {}
                        created = new LostItem(0, currentUser.getUserId(), nameField.getText(), catBox.getValue(),
                                descArea.getText(), locationField.getText(), dt, ItemStatus.OPEN, rew, currentUser.getPhone());
                    } else {
                        created = new FoundItem(0, currentUser.getUserId(), nameField.getText(), catBox.getValue(),
                                descArea.getText(), locationField.getText(), dt, ItemStatus.OPEN, extraField.getText(), currentUser.getName());
                    }
                    created.setImagePath(photoPathHolder[0]);
                    return created;
                } catch (IllegalArgumentException e) {
                    showAlert(Alert.AlertType.ERROR, "Validation Error", e.getMessage());
                    return null;
                }
            }
            return null;
        });

        Optional<Item> result = dialog.showAndWait();
        result.ifPresent(item -> {
            try {
                int id = itemDAO.insertItem(item);
                ReportExporter.logAuditEvent("ITEM_CREATED", "Reported " + item.getItemType() + " item #" + id + " (" + item.getName() + ")");
                refreshAllData();
                showAlert(Alert.AlertType.INFORMATION, "Success", "Item successfully recorded with ID #" + id);
            } catch (CampusTrackException e) {
                showAlert(Alert.AlertType.ERROR, "Database Insertion Failed", e.getMessage());
            }
        });
    }

    // Concept B: Submit Ownership Claim
    private void showClaimSubmissionDialog(Item selectedItem) {
        if (selectedItem == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a found item to claim.");
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Submit Ownership Claim");
        dialog.setHeaderText("Claiming Item #" + selectedItem.getItemId() + ": " + selectedItem.getName());

        ButtonType submitBtnType = new ButtonType("Submit Claim", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(submitBtnType, ButtonType.CANCEL);

        TextArea proofArea = new TextArea();
        proofArea.setPromptText("Serial No, Bill, Unique identifying features...");
        proofArea.setPrefRowCount(3);

        ImageView photoPreview = new ImageView();
        photoPreview.setFitWidth(140);
        photoPreview.setFitHeight(140);
        photoPreview.setPreserveRatio(true);
        photoPreview.setStyle("-fx-border-color: #cbd5e0; -fx-border-width: 1px;");

        String[] photoPathHolder = new String[1];
        Button attachPhotoBtn = new Button("Attach Proof Photo (Optional)");
        attachPhotoBtn.setOnAction(e -> {
            String path = promptAndCopyImage("claims", "claim_item" + selectedItem.getItemId());
            if (path != null) {
                photoPathHolder[0] = path;
                photoPreview.setImage(new Image(new File(path).toURI().toString()));
            }
        });

        VBox content = new VBox(10,
                new Label("Please provide proof of ownership:"), proofArea, attachPhotoBtn, photoPreview);
        content.setPadding(new Insets(10));
        dialog.getDialogPane().setContent(content);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isEmpty() || result.get() != submitBtnType) {
            return;
        }
        String proof = proofArea.getText();
        try {
            int claimId = claimManager.submitClaim(selectedItem.getItemId(), currentUser.getUserId(), proof, photoPathHolder[0]);
            ReportExporter.logAuditEvent("CLAIM_SUBMITTED", "User #" + currentUser.getUserId() + " claimed item #" + selectedItem.getItemId());
            refreshAllData();
            showAlert(Alert.AlertType.INFORMATION, "Claim Submitted",
                    "Ownership claim #" + claimId + " submitted successfully. A security officer will verify your proof.");
        } catch (CampusTrackException e) {
            showAlert(Alert.AlertType.ERROR, "Claim Submission Failed", e.getMessage());
        }
    }

    private void processClaimApproval(Claim claim, boolean approve) {
        if (claim == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a claim from the table.");
            return;
        }

        try {
            if (approve) {
                claimManager.approveClaim(claim.getClaimId(), claim.getItemId(), currentUser.getUserId(), "Verified by security desk.");
                ReportExporter.logAuditEvent("CLAIM_APPROVED", "Claim #" + claim.getClaimId() + " approved. Item marked RETURNED.");
                NotificationService.notifyUser(claim.getUserId(), "CLAIM_APPROVED",
                        "Your ownership claim for item #" + claim.getItemId() + " has been approved! Please collect it from Campus Security.",
                        claim.getItemId(), claim.getClaimId());
                showAlert(Alert.AlertType.INFORMATION, "Claim Approved", "Item marked as RETURNED to rightful owner.");
            } else {
                claimDAO.updateClaimStatus(claim.getClaimId(), "REJECTED", "Insufficient proof.", currentUser.getUserId());
                ReportExporter.logAuditEvent("CLAIM_REJECTED", "Claim #" + claim.getClaimId() + " rejected due to insufficient proof.");
                NotificationService.notifyUser(claim.getUserId(), "CLAIM_REJECTED",
                        "Your ownership claim for item #" + claim.getItemId() + " was rejected: insufficient proof. You may resubmit with stronger evidence.",
                        claim.getItemId(), claim.getClaimId());
                showAlert(Alert.AlertType.INFORMATION, "Claim Rejected", "Claim rejected.");
            }
            refreshAllData();
        } catch (CampusTrackException e) {
            showAlert(Alert.AlertType.ERROR, "Error Processing Claim", e.getMessage());
        }
    }

    private void deleteSelectedItem(Item item) {
        if (item == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select an item to delete.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete item #" + item.getItemId() + " (" + item.getName() + ")?", ButtonType.YES, ButtonType.NO);
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.YES) {
                try {
                    itemDAO.deleteItem(item.getItemId());
                    ReportExporter.logAuditEvent("ITEM_DELETED", "Deleted item #" + item.getItemId());
                    refreshAllData();
                    showAlert(Alert.AlertType.INFORMATION, "Deleted", "Item record removed.");
                } catch (CampusTrackException e) {
                    showAlert(Alert.AlertType.ERROR, "Delete Failed", e.getMessage());
                }
            }
        });
    }

    // Concept C: Export to CSV
    private void handleExportCSV() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Export Campus Items to CSV");
        fc.setInitialFileName("campustrack_items_export.csv");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files (*.csv)", "*.csv"));
        File file = fc.showSaveDialog(primaryStage);

        if (file != null) {
            try {
                ReportExporter.exportItemsToCSV(itemTableData, file);
                showAlert(Alert.AlertType.INFORMATION, "Export Successful",
                        "Successfully exported " + itemTableData.size() + " items to:\n" + file.getAbsolutePath());
                loadAuditLogs();
            } catch (CampusTrackException e) {
                showAlert(Alert.AlertType.ERROR, "Export Failed", e.getMessage());
            }
        }
    }

    // Concept C: Read CSV File
    private void handleReadCSV() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Select CSV File to Read");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files (*.csv)", "*.csv"));
        File file = fc.showOpenDialog(primaryStage);

        if (file != null) {
            try {
                List<String[]> lines = ReportExporter.readCSVLines(file);
                StringBuilder sb = new StringBuilder("Read " + lines.size() + " data row(s) from CSV:\n\n");
                for (int i = 0; i < Math.min(10, lines.size()); i++) {
                    sb.append(String.join(" | ", lines.get(i))).append("\n");
                }
                if (lines.size() > 10) {
                    sb.append("... and ").append(lines.size() - 10).append(" more rows.");
                }
                showAlert(Alert.AlertType.INFORMATION, "CSV File Content", sb.toString());
            } catch (CampusTrackException e) {
                showAlert(Alert.AlertType.ERROR, "CSV Read Failed", e.getMessage());
            }
        }
    }

    // Concept C: Object Serialization
    private void handleSerializeBackup() {
        File target = new File(BackupService.DEFAULT_BACKUP_FILENAME);
        try {
            BackupService.saveBackup(itemTableData, target);
            showAlert(Alert.AlertType.INFORMATION, "Serialization Successful",
                    "Serialized " + itemTableData.size() + " Item objects to binary snapshot:\n" + target.getAbsolutePath());
            loadAuditLogs();
        } catch (CampusTrackException e) {
            showAlert(Alert.AlertType.ERROR, "Serialization Error", e.getMessage());
        }
    }

    // Concept C: Object Deserialization
    private void handleDeserializeBackup() {
        File source = new File(BackupService.DEFAULT_BACKUP_FILENAME);
        if (!source.exists()) {
            showAlert(Alert.AlertType.WARNING, "No Backup Found", "Please perform a Save Object Backup first.");
            return;
        }

        try {
            List<Item> restored = BackupService.loadBackup(source);
            itemTableData.setAll(restored);
            statusLabel.setText("Restored " + restored.size() + " items directly from serialized binary snapshot.");
            showAlert(Alert.AlertType.INFORMATION, "Deserialization Successful",
                    "Successfully deserialized " + restored.size() + " Item objects into memory.\nData restored into TableView!");
            loadAuditLogs();
        } catch (CampusTrackException e) {
            showAlert(Alert.AlertType.ERROR, "Deserialization Error", e.getMessage());
        }
    }

    private void promptSwitchUser() {
        ChoiceDialog<String> dialog = new ChoiceDialog<>("Nikita Mewara (Student)",
                "Nikita Mewara (Student)",
                "Vedika Malhotra (Student)",
                "Inspector Ramesh Kumar (Security Officer)",
                "Dr. Sunita Sharma (Administrator)");
        dialog.setTitle("Switch Active Campus User");
        dialog.setHeaderText("Select User Profile for Demonstration:");
        dialog.setContentText("User:");

        Optional<String> result = dialog.showAndWait();
        result.ifPresent(selected -> {
            try {
                UserDAO userDAO = new UserDAO();
                int userId;
                if (selected.contains("Nikita")) {
                    userId = 1;
                } else if (selected.contains("Vedika")) {
                    userId = 2;
                } else if (selected.contains("Ramesh")) {
                    userId = 4;
                } else {
                    userId = 5;
                }
                currentUser = userDAO.getUserById(userId);
                // Rebuild header AND tabs: each role sees a different set of tabs/actions (RBAC).
                setTop(createHeader());
                mainTabPane = createMainTabPane();
                setCenter(mainTabPane);
                refreshAllData();
                statusLabel.setText("Active role switched to: " + currentUser.getRole());
            } catch (CampusTrackException e) {
                showAlert(Alert.AlertType.ERROR, "User Switch Failed", e.getMessage());
            }
        });
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
