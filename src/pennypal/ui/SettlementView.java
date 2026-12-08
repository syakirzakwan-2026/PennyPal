package pennypal.ui;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import pennypal.model.Settlement;
import pennypal.service.ExpenseManager;

/** Settlement screen: who owes whom, record payment, reliability. */
public class SettlementView {

    private AppContext ctx;

    public SettlementView(AppContext ctx) {
        this.ctx = ctx;
    }

    public Scene build() {
        String uid = ctx.currentUser.getUserId();

        Label title = new Label("Settlements");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        TableView<String[]> table = new TableView<>();
        TableColumn<String[], String> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[0]));
        TableColumn<String[], String> relCol = new TableColumn<>("Relationship");
        relCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[1]));
        TableColumn<String[], String> amtCol = new TableColumn<>("Outstanding (MYR)");
        amtCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[2]));
        TableColumn<String[], String> dueCol = new TableColumn<>("Due date");
        dueCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[3]));
        TableColumn<String[], String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[4]));
        table.getColumns().addAll(idCol, relCol, amtCol, dueCol, statusCol);
        table.setPlaceholder(new Label("No settlement records."));

        ObservableList<String[]> rows = FXCollections.observableArrayList();
        Settlement[] settlements = ctx.settlementManager.getSettlementsForUser(uid);
        for (int i = 0; i < settlements.length; i++) {
            Settlement s = settlements[i];
            String rel;
            if (s.getDebtorUserId().equals(uid)) {
                rel = "You owe " + nameOf(s.getCreditorUserId());
            } else {
                rel = nameOf(s.getDebtorUserId()) + " owes you";
            }
            boolean overdue = s.getStatus().equals(Settlement.STATUS_PENDING)
                    && pennypal.service.DateUtil.compareDates(pennypal.service.DateUtil.today(), s.getDueDate()) > 0;
            rows.add(new String[]{s.getSettlementId(), rel,
                    ExpenseManager.centsToString(s.getAmountInCents()),
                    s.getDueDate(),
                    s.getStatus() + (overdue ? " (OVERDUE)" : "")});
        }
        table.setItems(rows);

        // --- record payment ---
        Label payLabel = new Label("Record a payment on the selected settlement");
        payLabel.setStyle("-fx-font-weight: bold;");
        TextField amountField = new TextField();
        amountField.setPromptText("Amount, e.g. 50.00");
        Button payButton = new Button("Record payment");
        Label message = new Label();

        payButton.setOnAction(e -> {
            String[] selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showError("Select a settlement first.");
                return;
            }
            try {
                double amount = Double.parseDouble(amountField.getText().trim());
                long cents = Math.round(amount * 100);
                ctx.settlementManager.recordPayment(selected[0], cents, pennypal.service.DateUtil.today());
                ctx.fileManager.saveSettlements();
                SettlementView refreshed = new SettlementView(ctx);
                ctx.switchScene(refreshed.build(), "PennyPal - Settlements");
            } catch (NumberFormatException ex) {
                showError("Enter a valid amount like 50.00.");
            } catch (Exception ex) {
                showError(ex.getMessage());
            }
        });

        // --- reliability ---
        Label reliabilityLabel = new Label();
        reliabilityLabel.setWrapText(true);
        long[] reliability = ctx.settlementManager.calculateReliability();
        if (reliability == null) {
            reliabilityLabel.setText("On-time reliability: Not enough history (no eligible settled records).");
        } else {
            String percent = ExpenseManager.centsToString(reliability[0]);
            reliabilityLabel.setText("On-time reliability: " + percent + "% based on "
                    + reliability[1] + " eligible settled record(s).");
        }

        Button backButton = new Button("Back to dashboard");
        backButton.setOnAction(e -> {
            DashboardView dashboard = new DashboardView(ctx);
            ctx.switchScene(dashboard.build(), "PennyPal - Dashboard");
        });

        HBox payRow = new HBox(10, amountField, payButton);
        VBox root = new VBox(12, title, table, payLabel, payRow, message,
                reliabilityLabel, backButton);
        root.setPadding(new Insets(20));
        return new Scene(root, 820, 620);
    }

    private void showError(String text) {
        Alert alert = new Alert(Alert.AlertType.ERROR, text);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    private String nameOf(String userId) {
        pennypal.model.User u = ctx.userManager.findUserById(userId);
        return u == null ? userId : u.getFullName();
    }
}
