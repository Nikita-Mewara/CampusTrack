package com.campustrack.service;

import com.campustrack.dao.ItemDAO;
import com.campustrack.model.Item;
import com.campustrack.model.MatchResult;
import javafx.application.Platform;
import javafx.concurrent.Task;

import java.util.List;
import java.util.function.Consumer;

/**
 * ============================================================================
 * MANDATORY CONCEPT D: MULTITHREADING
 * BackgroundMatchTask executes the computationally heavy string similarity
 * and Levenshtein distance calculations asynchronously on a separate worker thread.
 *
 * Extends JavaFX Task<List<MatchResult>> and implements Runnable.
 * 1. UI remains 100% responsive without freezing.
 * 2. Progress notifications and results are passed back to the UI thread safely
 *    using Platform.runLater().
 * ============================================================================
 */
public class BackgroundMatchTask extends Task<List<MatchResult>> {

    private final ItemDAO itemDAO;
    private final MatchingEngine matchingEngine;
    private final Consumer<List<MatchResult>> onSuccessCallback;
    private final Consumer<Throwable> onErrorCallback;

    public BackgroundMatchTask(Consumer<List<MatchResult>> onSuccessCallback, Consumer<Throwable> onErrorCallback) {
        this.itemDAO = new ItemDAO();
        this.matchingEngine = new MatchingEngine();
        this.onSuccessCallback = onSuccessCallback;
        this.onErrorCallback = onErrorCallback;
    }

    @Override
    protected List<MatchResult> call() throws Exception {
        updateMessage("Initializing Multithreaded Matching Engine...");
        updateProgress(0, 100);

        // Simulate asynchronous background scan
        Thread.sleep(300);

        updateMessage("Fetching item records from database...");
        updateProgress(20, 100);
        List<Item> allItems = itemDAO.getAllItems();

        updateMessage("Analyzing " + allItems.size() + " items across categories...");
        updateProgress(50, 100);
        Thread.sleep(300); // Allow UI to demonstrate background progress

        updateMessage("Running Levenshtein similarity algorithm on background thread: " + Thread.currentThread().getName());
        updateProgress(75, 100);

        List<MatchResult> matches = matchingEngine.findMatches(allItems);

        // Notify the student who reported the lost item about strong matches
        for (MatchResult m : matches) {
            if (m.getMatchScore() >= 50.0) {
                String msg = String.format(
                        "Potential match found (%.1f%% confidence) for your lost item '%s' - a similar item was reported found: '%s' at %s.",
                        m.getMatchScore(), m.getLostItem().getName(), m.getFoundItem().getName(), m.getFoundItem().getLocation());
                NotificationService.notifyUser(m.getLostItem().getUserId(), "MATCH", msg, m.getFoundItem().getItemId(), null);
            }
        }

        updateProgress(100, 100);
        updateMessage("Analysis complete. Found " + matches.size() + " potential match(es).");
        return matches;
    }

    @Override
    protected void succeeded() {
        super.succeeded();
        List<MatchResult> results = getValue();
        if (onSuccessCallback != null) {
            // Ensure UI callback runs on JavaFX Application Thread
            Platform.runLater(() -> onSuccessCallback.accept(results));
        }
    }

    @Override
    protected void failed() {
        super.failed();
        Throwable ex = getException();
        if (onErrorCallback != null) {
            Platform.runLater(() -> onErrorCallback.accept(ex));
        }
    }
}
