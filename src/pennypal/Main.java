package pennypal;

import java.io.File;

import javafx.application.Application;
import javafx.stage.Stage;
import pennypal.ai.AIHelper;
import pennypal.data.FileManager;
import pennypal.service.CurrencyConverter;
import pennypal.service.ExpenseManager;
import pennypal.service.GroupManager;
import pennypal.service.ReminderManager;
import pennypal.service.SettlementManager;
import pennypal.service.UserManager;
import pennypal.ui.AppContext;
import pennypal.ui.LoginView;

/**
 * PennyPal entry point.
 * JavaFX frontend; all business logic stays in the service layer.
 */
public class Main extends Application {

    @Override
    public void start(Stage stage) {
        // --- build the service layer ---
        UserManager userManager = new UserManager();
        GroupManager groupManager = new GroupManager(userManager);
        SettlementManager settlementManager = new SettlementManager();
        ExpenseManager expenseManager = new ExpenseManager(groupManager, settlementManager);
        ReminderManager reminderManager = new ReminderManager(settlementManager, userManager);
        CurrencyConverter currencyConverter = new CurrencyConverter();
        pennypal.service.TripManager tripManager = new pennypal.service.TripManager(userManager);
        FileManager fileManager = new FileManager(userManager, groupManager, expenseManager,
                settlementManager, reminderManager, currencyConverter, tripManager);
        AIHelper aiHelper = new AIHelper();

        // --- load saved data (files created when missing) ---
        try {
            fileManager.loadAll();
        } catch (Exception e) {
            System.out.println("Warning: data load problem: " + e.getMessage());
        }

        // --- first run: seed the safe demo dataset ---
        File dataDir = new File("data/users.txt");
        boolean fresh = !dataDir.exists() || userManager.getUserCount() == 0;
        if (fresh) {
            try {
                DemoData.seed(userManager, groupManager, expenseManager, settlementManager);
                fileManager.saveAll();
                System.out.println("Seeded demo dataset (students A-D, Apartment Demo group).");
            } catch (Exception e) {
                System.out.println("Warning: demo seeding problem: " + e.getMessage());
            }
        }

        // --- login screen ---
        AppContext ctx = new AppContext(userManager, groupManager, expenseManager,
                settlementManager, reminderManager, currencyConverter, fileManager, aiHelper);
        ctx.stage = stage;
        LoginView loginView = new LoginView(ctx);
        ctx.switchScene(loginView.build(), "PennyPal - Login");

        stage.setOnCloseRequest(e -> {
            try {
                fileManager.saveAll();
            } catch (Exception ex) {
                System.out.println("Warning: final save failed: " + ex.getMessage());
            }
        });
    }

    public static void main(String[] args) {
        launch(args);
    }
}
