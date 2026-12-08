package pennypal.ui;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import pennypal.model.LivingCostProfile;
import pennypal.service.CurrencyConverter;
import pennypal.service.ExpenseManager;

/** Tools screen: cost-of-living estimates and stored-rate currency conversion. */
public class ToolsView {

    private AppContext ctx;

    public ToolsView(AppContext ctx) {
        this.ctx = ctx;
    }

    public Scene build() {
        Label title = new Label("Reference Tools");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        Label notice = new Label("All figures below come from locally stored reference data. "
                + "They are NOT live rates or live prices.");
        notice.setWrapText(true);
        notice.setStyle("-fx-text-fill: #8a6d00;");

        // --- cost of living ---
        Label costLabel = new Label("Cost-of-living estimate by area");
        costLabel.setStyle("-fx-font-weight: bold;");
        ComboBox<String> areaBox = new ComboBox<>();
        String[] areas = ctx.currencyConverter.getAllAreas();
        for (int i = 0; i < areas.length; i++) {
            areaBox.getItems().add(areas[i]);
        }
        Label costResult = new Label();
        costResult.setWrapText(true);

        areaBox.setOnAction(e -> {
            String area = areaBox.getValue();
            LivingCostProfile[] rows = ctx.currencyConverter.getLivingCostsForArea(area);
            if (rows.length == 0) {
                costResult.setText("No reference data available for this area.");
                return;
            }
            StringBuilder sb = new StringBuilder();
            long total = 0;
            for (int i = 0; i < rows.length; i++) {
                LivingCostProfile row = rows[i];
                sb.append(row.getCategory()).append(": ")
                        .append(row.getCurrency()).append(" ")
                        .append(ExpenseManager.centsToString(row.getEstimatedAmountInCents()))
                        .append("  [").append(row.getDataType()).append("] source: ")
                        .append(row.getSource()).append(", updated: ").append(row.getLastUpdated())
                        .append("\n");
                total += row.getEstimatedAmountInCents();
            }
            sb.append("Estimated monthly total: ").append(rows[0].getCurrency()).append(" ")
                    .append(ExpenseManager.centsToString(total));
            costResult.setText(sb.toString());
        });

        // --- currency converter ---
        Label convertLabel = new Label("Currency conversion (stored reference rates)");
        convertLabel.setStyle("-fx-font-weight: bold;");
        TextField amountField = new TextField();
        amountField.setPromptText("Amount e.g. 200.00");
        ComboBox<String> fromBox = new ComboBox<>();
        ComboBox<String> toBox = new ComboBox<>();
        String[] currencies = {"MYR", "BDT", "IDR", "USD", "SGD", "PKR", "INR", "CNY"};
        fromBox.getItems().addAll(currencies);
        toBox.getItems().addAll(currencies);
        fromBox.setValue("MYR");
        toBox.setValue("BDT");
        Label convertResult = new Label();
        convertResult.setWrapText(true);

        Button convertButton = new Button("Convert");
        convertButton.setOnAction(e -> {
            try {
                double amount = Double.parseDouble(amountField.getText().trim());
                long cents = Math.round(amount * 100);
                String from = fromBox.getValue();
                String to = toBox.getValue();
                long result = ctx.currencyConverter.convertCents(cents, from, to);
                if (result < 0) {
                    convertResult.setText("Unsupported currency pair: " + from + " to " + to
                            + ". No stored reference rate exists for this pair.");
                    return;
                }
                convertResult.setText(ExpenseManager.centsToString(cents) + " " + from + " = "
                        + ExpenseManager.centsToString(result) + " " + to + "\n"
                        + ctx.currencyConverter.getRateMetadata(from, to));
            } catch (NumberFormatException ex) {
                convertResult.setText("Please enter a valid amount like 200.00.");
            }
        });

        Button backButton = new Button("Back to dashboard");
        backButton.setOnAction(e -> {
            DashboardView dashboard = new DashboardView(ctx);
            ctx.switchScene(dashboard.build(), "PennyPal - Dashboard");
        });

        HBox convertRow = new HBox(10, amountField, fromBox, new Label("to"), toBox, convertButton);
        VBox root = new VBox(12, title, notice, costLabel, areaBox, costResult,
                convertLabel, convertRow, convertResult, backButton);
        root.setPadding(new Insets(20));
        return new Scene(root, 720, 620);
    }
}
