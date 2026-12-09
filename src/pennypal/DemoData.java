package pennypal;

import pennypal.model.Expense;
import pennypal.service.ExpenseManager;
import pennypal.service.GroupManager;
import pennypal.service.SettlementManager;
import pennypal.service.UserManager;
import pennypal.exception.InvalidExpenseException;

/**
 * Seeds the safe demo dataset described in 06-testing-and-integration.md:
 * Students A-D, one group "Apartment Demo", RM200 groceries split equally,
 * B pays, C pending, D overdue (due date in the past).
 */
public class DemoData {

    public static void seed(UserManager userManager, GroupManager groupManager,
                            ExpenseManager expenseManager, SettlementManager settlementManager)
            throws Exception {
        // admin account for the System Overview (admin@pennypal.test / admin123)
        userManager.createAdmin("System Admin", "admin@pennypal.test", "admin123", "standard");

        pennypal.model.Student a = userManager.registerStudent("Student A", "studentA", "studenta@example.test",
                "pass", "Example University", "Kuala Lumpur", "Bangsar", "MYR", "EN");
        pennypal.model.Student b = userManager.registerStudent("Student B", "studentB", "studentb@example.test",
                "pass", "Example University", "Kuala Lumpur", "Bangsar", "BDT", "EN");
        pennypal.model.Student c = userManager.registerStudent("Student C", "studentC", "studentc@example.test",
                "pass", "Example University", "Kuala Lumpur", "Bangsar", "IDR", "BM");
        pennypal.model.Student d = userManager.registerStudent("Student D", "studentD", "studentd@example.test",
                "pass", "Example University", "Kuala Lumpur", "Bangsar", "SGD", "EN");

        groupManager.createGroup("Apartment Demo", a.getUserId(), pennypal.service.DateUtil.today());
        groupManager.addMember("G001", b.getUserId());
        groupManager.addMember("G001", c.getUserId());
        groupManager.addMember("G001", d.getUserId());

        String[] allFour = {a.getUserId(), b.getUserId(), c.getUserId(), d.getUserId()};
        Expense created = expenseManager.createEqualSplitExpense("G001", "Groceries",
                20000, a.getUserId(), allFour, pennypal.service.DateUtil.today());

        // Student B pays RM50 on time; C stays pending; D gets an overdue due date.
        pennypal.model.Settlement[] settlements = settlementManager.getSettlementsArray();
        int count = settlementManager.getSettlementCount();
        for (int i = 0; i < count; i++) {
            pennypal.model.Settlement s = settlements[i];
            if (s.getExpenseId().equals(created.getExpenseId())) {
                if (s.getDebtorUserId().equals(b.getUserId())) {
                    settlementManager.recordPayment(s.getSettlementId(), 5000,
                            pennypal.service.DateUtil.today());
                } else if (s.getDebtorUserId().equals(d.getUserId())) {
                    // due 14 days ago for the reminder demonstration
                    s.setDueDate(pennypal.service.DateUtil.addDays(
                            pennypal.service.DateUtil.today(), -14));
                }
            }
        }
    }
}
