package pennypal;

import java.io.File;

import pennypal.ai.AIHelper;
import pennypal.data.FileManager;
import pennypal.service.CurrencyConverter;
import pennypal.service.ExpenseManager;
import pennypal.service.GroupManager;
import pennypal.service.ReminderManager;
import pennypal.service.SettlementManager;
import pennypal.service.UserManager;
import pennypal.web.WebServer;

/**
 * Web entry point: same backend services and same text-file persistence
 * as the JavaFX app, but serves the HTML/CSS/JS frontend from web/ at
 * http://localhost:8080
 */
public class MainWeb {

    public static void main(String[] args) throws Exception {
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

        try {
            fileManager.loadAll();
        } catch (Exception e) {
            System.out.println("Warning: data load problem: " + e.getMessage());
        }

        File dataDir = new File("data/users.txt");
        if (!dataDir.exists() || userManager.getUserCount() == 0) {
            try {
                DemoData.seed(userManager, groupManager, expenseManager, settlementManager);
                fileManager.saveAll();
                System.out.println("Seeded demo dataset (students A-D, Apartment Demo group).");
            } catch (Exception e) {
                System.out.println("Warning: demo seeding problem: " + e.getMessage());
            }
        }

        int port = 8080;
        // Render and other hosts assign the port via the PORT environment variable
        String portEnv = System.getenv("PORT");
        if (portEnv != null) {
            try {
                port = Integer.parseInt(portEnv);
            } catch (NumberFormatException ignored) {
            }
        }
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException ignored) {
            }
        }
        new WebServer(userManager, groupManager, expenseManager, settlementManager,
                reminderManager, currencyConverter, fileManager, aiHelper, tripManager).start(port);
    }
}
