package pennypal.ui;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import pennypal.ai.AIServiceException;
import pennypal.model.Expense;
import pennypal.model.LivingCostProfile;
import pennypal.service.ExpenseManager;

import java.time.LocalDate;
import java.time.Month;

/** AI insights screen: builds a summary from real records and calls AIHelper. */
public class AIInsightsView {

    private AppContext ctx;

    public AIInsightsView(AppContext ctx) {
        this.ctx = ctx;
    }

    public Scene build() {
        Label title = new Label("PennyPal AI - Group Financial Insights");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        Label selectLabel = new Label("Choose a group to analyse:");
        ComboBox<String> groupBox = new ComboBox<>();
        pennypal.model.ExpenseGroup[] groups = ctx.groupManager.getGroupsForUser(ctx.currentUser.getUserId());
        for (int i = 0; i < groups.length; i++) {
            groupBox.getItems().add(groups[i].getGroupId() + " - " + groups[i].getGroupName());
        }

        Button generateButton = new Button("Generate Insights");
        generateButton.disableProperty().bind(groupBox.valueProperty().isNull());

        javafx.scene.control.TextArea output = new javafx.scene.control.TextArea();
        output.setEditable(false);
        output.setWrapText(true);
        output.setPrefHeight(380);

        Label note = new Label("Java calculates the summary; the AI only explains it. "
                + "If the AI service is unavailable, all other features keep working.");

        generateButton.setOnAction(e -> {
            String groupId = groupBox.getValue().split(" - ")[0];
            String groupName = ctx.groupManager.findGroupById(groupId).getGroupName();
            output.setText("Calculating summary and contacting AI service...");
            generateButton.setDisable(true);

            // run in a background thread so the UI stays responsive
            Thread worker = new Thread(() -> {
                try {
                    String prompt = buildPrompt(groupId, groupName);
                    String reply = ctx.aiHelper.ask(prompt);
                    ctx.aiHelper.logResponse(ctx.currentUser.getUserId(), "AI_INSIGHTS",
                            "Group spending summary for " + groupName, reply);
                    javafx.application.Platform.runLater(() -> output.setText(reply));
                } catch (AIServiceException ex) {
                    javafx.application.Platform.runLater(() -> output.setText(
                            "AI insights are temporarily unavailable: " + ex.getMessage()
                                    + "\nYour expense records and other features are still available."));
                } finally {
                    javafx.application.Platform.runLater(() -> generateButton.setDisable(false));
                }
            });
            worker.setDaemon(true);
            worker.start();
        });

        Button backButton = new Button("Back to dashboard");
        backButton.setOnAction(e -> {
            DashboardView dashboard = new DashboardView(ctx);
            ctx.switchScene(dashboard.build(), "PennyPal - Dashboard");
        });

        VBox root = new VBox(12, title, selectLabel, groupBox, generateButton, output, note, backButton);
        root.setPadding(new Insets(20));
        return new Scene(root, 760, 640);
    }

    /** Builds the prompt from Java-calculated facts (doc 07 section 7). */
    private String buildPrompt(String groupId, String groupName) {
        Expense[] expenses = ctx.expenseManager.getExpensesForGroup(groupId);

        long thisMonthTotal = 0;
        long lastMonthTotal = 0;
        LocalDate now = LocalDate.now();
        int thisMonth = now.getMonthValue();
        int thisYear = now.getYear();

        // fixed category scan over known category keywords
        String[] categoryNames = {"Food", "Rent", "Utilities", "Transport", "Other"};
        long[] categoryTotals = new long[categoryNames.length];

        for (int i = 0; i < expenses.length; i++) {
            Expense exp = expenses[i];
            long cents = exp.getTotalCents();
            String monthText = exp.getExpenseDate().length() >= 7 ? exp.getExpenseDate().substring(5, 7) : "";
            String yearText = exp.getExpenseDate().length() >= 4 ? exp.getExpenseDate().substring(0, 4) : "";
            try {
                if (Integer.parseInt(yearText) == thisYear) {
                    int m = Integer.parseInt(monthText);
                    if (m == thisMonth) {
                        thisMonthTotal += cents;
                    } else if (m == thisMonth - 1) {
                        lastMonthTotal += cents;
                    }
                }
            } catch (NumberFormatException ignored) {
            }

            String d = exp.getDescription().toLowerCase();
            int cat = categoryNames.length - 1; // Other
            if (d.contains("grocer") || d.contains("food") || d.contains("meal") || d.contains("dinner")
                    || d.contains("lunch") || d.contains("breakfast")) {
                cat = 0;
            } else if (d.contains("rent")) {
                cat = 1;
            } else if (d.contains("electric") || d.contains("water") || d.contains("internet")
                    || d.contains("wifi") || d.contains("utility")) {
                cat = 2;
            } else if (d.contains("grab") || d.contains("bus") || d.contains("transport")
                    || d.contains("fuel") || d.contains("taxi")) {
                cat = 3;
            }
            categoryTotals[cat] += cents;
        }

        String[] categoryStrings = new String[categoryNames.length];
        for (int i = 0; i < categoryNames.length; i++) {
            categoryStrings[i] = ExpenseManager.centsToString(categoryTotals[i]);
        }

        Month monthName = Month.of(thisMonth);
        String period = monthName + " " + thisYear;
        return pennypal.ai.AIHelper.buildInsightsPrompt(groupName, period,
                ExpenseManager.centsToString(thisMonthTotal),
                ExpenseManager.centsToString(lastMonthTotal),
                categoryNames, categoryStrings, "MYR");
    }
}
