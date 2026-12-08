package pennypal.ui;

import javafx.stage.Stage;
import pennypal.ai.AIHelper;
import pennypal.data.FileManager;
import pennypal.model.User;
import pennypal.service.CurrencyConverter;
import pennypal.service.ExpenseManager;
import pennypal.service.GroupManager;
import pennypal.service.ReminderManager;
import pennypal.service.SettlementManager;
import pennypal.service.UserManager;

/**
 * Shared application context: holds all service managers, the logged-in
 * user and the primary stage. GUI classes call service methods through
 * this context; they never calculate finances or touch files directly.
 */
public class AppContext {

    public final UserManager userManager;
    public final GroupManager groupManager;
    public final ExpenseManager expenseManager;
    public final SettlementManager settlementManager;
    public final ReminderManager reminderManager;
    public final CurrencyConverter currencyConverter;
    public final FileManager fileManager;
    public final AIHelper aiHelper;

    public User currentUser;
    public Stage stage;

    public AppContext(UserManager userManager, GroupManager groupManager,
                      ExpenseManager expenseManager, SettlementManager settlementManager,
                      ReminderManager reminderManager, CurrencyConverter currencyConverter,
                      FileManager fileManager, AIHelper aiHelper) {
        this.userManager = userManager;
        this.groupManager = groupManager;
        this.expenseManager = expenseManager;
        this.settlementManager = settlementManager;
        this.reminderManager = reminderManager;
        this.currencyConverter = currencyConverter;
        this.fileManager = fileManager;
        this.aiHelper = aiHelper;
    }

    public void switchScene(javafx.scene.Scene scene, String title) {
        stage.setScene(scene);
        stage.setTitle(title);
        stage.show();
    }
}
