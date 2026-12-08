package pennypal.ui;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import pennypal.model.User;
import pennypal.service.ExpenseManager;

/** Group details: expense history, members, add expense, add member. */
public class GroupView {

    private AppContext ctx;
    private String groupId;

    public GroupView(AppContext ctx, String groupId) {
        this.ctx = ctx;
        this.groupId = groupId;
    }

    public Scene build() {
        String groupName = ctx.groupManager.findGroupById(groupId).getGroupName();

        Label title = new Label("Group: " + groupName + " (" + groupId + ")");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        // --- members ---
        String[] members = ctx.groupManager.getMemberIds(groupId);
        StringBuilder memberList = new StringBuilder("Members: ");
        for (int i = 0; i < members.length; i++) {
            memberList.append(nameOf(members[i]));
            if (i < members.length - 1) {
                memberList.append(", ");
            }
        }
        Label membersLabel = new Label(memberList.toString());
        membersLabel.setWrapText(true);

        // --- expenses table ---
        TableView<String[]> expenseTable = new TableView<>();
        TableColumn<String[], String> expId = new TableColumn<>("ID");
        expId.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[0]));
        TableColumn<String[], String> desc = new TableColumn<>("Description");
        desc.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[1]));
        TableColumn<String[], String> amt = new TableColumn<>("Total (MYR)");
        amt.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[2]));
        TableColumn<String[], String> payer = new TableColumn<>("Paid by");
        payer.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[3]));
        TableColumn<String[], String> date = new TableColumn<>("Date");
        date.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[4]));
        TableColumn<String[], String> shares = new TableColumn<>("Shares");
        shares.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[5]));
        expenseTable.getColumns().addAll(expId, desc, amt, payer, date, shares);
        expenseTable.setPlaceholder(new Label("No expenses recorded in this group yet."));

        ObservableList<String[]> rows = FXCollections.observableArrayList();
        pennypal.model.Expense[] expenses = ctx.expenseManager.getExpensesForGroup(groupId);
        for (int i = 0; i < expenses.length; i++) {
            pennypal.model.Expense exp = expenses[i];
            StringBuilder shareText = new StringBuilder();
            pennypal.model.ExpenseShare[] sharesList = ctx.expenseManager.getSharesForExpense(exp.getExpenseId());
            for (int j = 0; j < sharesList.length; j++) {
                shareText.append(nameOf(sharesList[j].getParticipantUserId()))
                        .append("=")
                        .append(ExpenseManager.centsToString(sharesList[j].getShareInCents()));
                if (j < sharesList.length - 1) {
                    shareText.append(", ");
                }
            }
            rows.add(new String[]{exp.getExpenseId(), exp.getDescription(),
                    ExpenseManager.centsToString(exp.getTotalCents()),
                    nameOf(exp.getPayerUserId()), exp.getExpenseDate(), shareText.toString()});
        }
        expenseTable.setItems(rows);

        // --- add expense controls ---
        Label addExpenseLabel = new Label("Add expense (equal split)");
        addExpenseLabel.setStyle("-fx-font-weight: bold;");
        ComboBox<String> payerBox = new ComboBox<>();
        ComboBox<String> amountField = new ComboBox<>();
        amountField.setEditable(true);
        amountField.setPromptText("Amount, e.g. 200.00");
        javafx.scene.control.TextField descField = new javafx.scene.control.TextField();
        descField.setPromptText("Description");

        HBox participantRow = new HBox(10);
        VBox participantChecks = new VBox(4);
        // a CheckBox per member, in stable member order
        javafx.scene.control.CheckBox[] checks = new javafx.scene.control.CheckBox[members.length];
        for (int i = 0; i < members.length; i++) {
            checks[i] = new javafx.scene.control.CheckBox(nameOf(members[i]) + " (" + members[i] + ")");
            checks[i].setSelected(true);
            participantChecks.getChildren().add(checks[i]);
        }
        participantRow.getChildren().add(participantChecks);

        ObservableList<String> memberOptions = FXCollections.observableArrayList();
        for (int i = 0; i < members.length; i++) {
            memberOptions.add(members[i] + " - " + nameOf(members[i]));
        }
        payerBox.setItems(memberOptions);
        if (!memberOptions.isEmpty()) {
            payerBox.setValue(memberOptions.get(0));
        }

        Label expenseMessage = new Label();

        Button addExpenseButton = new Button("Add expense");
        addExpenseButton.setOnAction(e -> {
            try {
                String amountText = amountField.getEditor().getText().trim();
                double amount = Double.parseDouble(amountText);
                long totalCents = Math.round(amount * 100);
                String payerId = payerBox.getValue() == null ? "" : payerBox.getValue().split(" - ")[0];

                // selected participants in stable member order
                int selected = 0;
                for (int i = 0; i < checks.length; i++) {
                    if (checks[i].isSelected()) {
                        selected++;
                    }
                }
                String[] participants = new String[selected];
                int index = 0;
                for (int i = 0; i < checks.length; i++) {
                    if (checks[i].isSelected()) {
                        participants[index] = members[i];
                        index++;
                    }
                }

                ctx.expenseManager.createEqualSplitExpense(groupId, descField.getText(),
                        totalCents, payerId, participants, pennypal.service.DateUtil.today());
                ctx.fileManager.saveExpenses();
                ctx.fileManager.saveExpenseShares();
                ctx.fileManager.saveSettlements();
                expenseMessage.setStyle("-fx-text-fill: #076e1f;");
                expenseMessage.setText("Expense added and saved. Settlement obligations were created.");
                GroupView refreshed = new GroupView(ctx, groupId);
                ctx.switchScene(refreshed.build(), "PennyPal - Group");
            } catch (NumberFormatException ex) {
                expenseMessage.setStyle("-fx-text-fill: #b00020;");
                expenseMessage.setText("Please enter a valid amount like 200.00.");
            } catch (Exception ex) {
                expenseMessage.setStyle("-fx-text-fill: #b00020;");
                expenseMessage.setText(ex.getMessage());
            }
        });

        // --- add member ---
        Label addMemberLabel = new Label("Add member (registered students only)");
        addMemberLabel.setStyle("-fx-font-weight: bold;");
        ComboBox<String> newMemberBox = new ComboBox<>();
        User[] nonMembers = ctx.groupManager.getNonMembers(groupId);
        for (int i = 0; i < nonMembers.length; i++) {
            newMemberBox.getItems().add(nonMembers[i].getUserId() + " - " + nonMembers[i].getFullName());
        }
        Label memberMessage = new Label();
        Button addMemberButton = new Button("Add member");
        addMemberButton.setOnAction(e -> {
            String choice = newMemberBox.getValue();
            if (choice == null || choice.isEmpty()) {
                memberMessage.setStyle("-fx-text-fill: #b00020;");
                memberMessage.setText("Select a student to add.");
                return;
            }
            String newId = choice.split(" - ")[0];
            boolean ok = ctx.groupManager.addMember(groupId, newId);
            if (ok) {
                try {
                    ctx.fileManager.saveMemberships();
                } catch (Exception ex) {
                    memberMessage.setText("Saved in memory, but file save failed: " + ex.getMessage());
                    return;
                }
                GroupView refreshed = new GroupView(ctx, groupId);
                ctx.switchScene(refreshed.build(), "PennyPal - Group");
            } else {
                memberMessage.setStyle("-fx-text-fill: #b00020;");
                memberMessage.setText("Could not add member (unknown user or already a member).");
            }
        });

        Button backButton = new Button("Back to dashboard");
        backButton.setOnAction(e -> {
            DashboardView dashboard = new DashboardView(ctx);
            ctx.switchScene(dashboard.build(), "PennyPal - Dashboard");
        });

        VBox root = new VBox(12, title, membersLabel, new Label("Expense history"),
                expenseTable, addExpenseLabel, descField, amountField, payerBox,
                new Label("Participants (equal split among selected):"),
                participantChecks, addExpenseButton, expenseMessage,
                addMemberLabel, newMemberBox, addMemberButton, memberMessage, backButton);
        root.setPadding(new Insets(20));
        return new Scene(root, 880, 900);
    }

    private String nameOf(String userId) {
        User u = ctx.userManager.findUserById(userId);
        return u == null ? userId : u.getFullName();
    }
}
