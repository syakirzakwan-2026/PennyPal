package pennypal.ui;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import pennypal.model.ExpenseGroup;
import pennypal.model.Reminder;
import pennypal.model.Settlement;
import pennypal.service.ExpenseManager;
import pennypal.service.ReminderManager;

import java.time.LocalDate;

/** Dashboard: groups, outstanding balances, pending settlements and reminders. */
public class DashboardView {

    private AppContext ctx;

    public DashboardView(AppContext ctx) {
        this.ctx = ctx;
    }

    public Scene build() {
        String uid = ctx.currentUser.getUserId();

        Label welcome = new Label("Welcome, " + ctx.currentUser.getFullName()
                + " (" + ctx.currentUser.getRoleName() + ")");
        welcome.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        // --- groups table ---
        Label groupsLabel = new Label("Your groups");
        groupsLabel.setStyle("-fx-font-weight: bold;");
        TableView<String[]> groupsTable = new TableView<>();
        TableColumn<String[], String> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[0]));
        TableColumn<String[], String> nameCol = new TableColumn<>("Group");
        nameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[1]));
        groupsTable.getColumns().addAll(idCol, nameCol);
        groupsTable.setPlaceholder(new Label("You are not in any group yet."));

        ExpenseGroup[] groups = ctx.groupManager.getGroupsForUser(uid);
        ObservableList<String[]> groupRows = FXCollections.observableArrayList();
        for (int i = 0; i < groups.length; i++) {
            groupRows.add(new String[]{groups[i].getGroupId(), groups[i].getGroupName()});
        }
        groupsTable.setItems(groupRows);

        // --- settlements table ---
        Label settleLabel = new Label("Your settlements");
        settleLabel.setStyle("-fx-font-weight: bold;");
        TableView<String[]> settleTable = new TableView<>();
        TableColumn<String[], String> stCol = new TableColumn<>("Settlement");
        stCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[0]));
        TableColumn<String[], String> whoCol = new TableColumn<>("Owes / Owed by");
        whoCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[1]));
        TableColumn<String[], String> amtCol = new TableColumn<>("Amount (MYR)");
        amtCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[2]));
        TableColumn<String[], String> dueCol = new TableColumn<>("Due");
        dueCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[3]));
        TableColumn<String[], String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[4]));
        settleTable.getColumns().addAll(stCol, whoCol, amtCol, dueCol, statusCol);
        settleTable.setPlaceholder(new Label("No settlements yet."));

        Settlement[] settlements = ctx.settlementManager.getSettlementsForUser(uid);
        ObservableList<String[]> settleRows = FXCollections.observableArrayList();
        for (int i = 0; i < settlements.length; i++) {
            Settlement s = settlements[i];
            String direction;
            if (s.getDebtorUserId().equals(uid)) {
                direction = "You owe " + nameOf(s.getCreditorUserId());
            } else {
                direction = nameOf(s.getDebtorUserId()) + " owes you";
            }
            boolean overdue = s.getStatus().equals(Settlement.STATUS_PENDING)
                    && pennypal.service.DateUtil.compareDates(pennypal.service.DateUtil.today(), s.getDueDate()) > 0;
            String status = s.getStatus() + (overdue ? " (OVERDUE)" : "");
            settleRows.add(new String[]{s.getSettlementId(), direction,
                    ExpenseManager.centsToString(s.getAmountInCents()), s.getDueDate(), status});
        }
        settleTable.setItems(settleRows);

        // --- reminders ---
        ctx.reminderManager.generateDueReminders(pennypal.service.DateUtil.today());
        try {
            ctx.fileManager.saveSettlements();
            ctx.fileManager.saveReminders();
        } catch (Exception e) {
            System.out.println("Warning: could not save reminder state: " + e.getMessage());
        }
        Label reminderLabel = new Label("Your reminders");
        reminderLabel.setStyle("-fx-font-weight: bold;");
        VBox reminderBox = new VBox(4);
        Reminder[] reminders = ctx.reminderManager.getRemindersForUser(uid);
        if (reminders.length == 0) {
            Label none = new Label("No reminders.");
            none.setStyle("-fx-text-fill: #666;");
            reminderBox.getChildren().add(none);
        } else {
            for (int i = 0; i < reminders.length; i++) {
                Label r = new Label("• " + reminders[i].getMessage()
                        + (reminders[i].getStatus().equals(pennypal.model.Reminder.STATUS_UNREAD) ? "  [NEW]" : ""));
                r.setWrapText(true);
                reminderBox.getChildren().add(r);
            }
        }

        // --- navigation ---
        HBox nav = new HBox(10);
        Button openGroup = new Button("Open selected group");
        openGroup.disableProperty().bind(groupsTable.getSelectionModel().selectedItemProperty().isNull());
        openGroup.setOnAction(e -> {
            String groupId = groupsTable.getSelectionModel().getSelectedItem()[0];
            if (!ctx.groupManager.isMember(groupId, uid)) {
                showAlert("Access denied: you are not a member of this group.");
                return;
            }
            GroupView groupView = new GroupView(ctx, groupId);
            ctx.switchScene(groupView.build(), "PennyPal - Group");
        });
        Button settleButton = new Button("Settlements");
        settleButton.setOnAction(e -> {
            SettlementView view = new SettlementView(ctx);
            ctx.switchScene(view.build(), "PennyPal - Settlements");
        });
        Button insightsButton = new Button("AI Insights");
        insightsButton.setOnAction(e -> {
            AIInsightsView view = new AIInsightsView(ctx);
            ctx.switchScene(view.build(), "PennyPal - AI Insights");
        });
        Button toolsButton = new Button("Tools");
        toolsButton.setOnAction(e -> {
            ToolsView view = new ToolsView(ctx);
            ctx.switchScene(view.build(), "PennyPal - Tools");
        });
        Button logoutButton = new Button("Log out");
        logoutButton.setOnAction(e -> {
            ctx.currentUser = null;
            LoginView login = new LoginView(ctx);
            ctx.switchScene(login.build(), "PennyPal - Login");
        });
        nav.getChildren().addAll(openGroup, settleButton, insightsButton, toolsButton, logoutButton);

        VBox root = new VBox(12, welcome, groupsLabel, groupsTable, settleLabel, settleTable,
                reminderLabel, reminderBox, nav);
        root.setPadding(new Insets(20));
        return new Scene(root, 860, 700);
    }

    private String nameOf(String userId) {
        pennypal.model.User u = ctx.userManager.findUserById(userId);
        return u == null ? userId : u.getFullName();
    }

    private void showAlert(String text) {
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                javafx.scene.control.Alert.AlertType.WARNING, text);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
