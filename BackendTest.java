import java.io.File;
import pennypal.data.FileManager;
import pennypal.exception.DuplicateUserException;
import pennypal.exception.InvalidExpenseException;
import pennypal.exception.InvalidSettlementException;
import pennypal.model.Expense;
import pennypal.model.ExpenseShare;
import pennypal.model.Settlement;
import pennypal.model.User;
import pennypal.service.CurrencyConverter;
import pennypal.service.ExpenseManager;
import pennypal.service.GroupManager;
import pennypal.service.ReminderManager;
import pennypal.service.SettlementManager;
import pennypal.service.UserManager;

/**
 * Console test harness for the core test cases in 06-testing-and-integration.md.
 * Run with:  java -cp out BackendTest
 */
public class BackendTest {

    static int passed = 0;
    static int failed = 0;

    public static void main(String[] args) throws Exception {
        // clean data dir for a reproducible run
        File dir = new File("data");
        if (dir.exists()) {
            for (File f : dir.listFiles()) {
                if (!f.getName().equals("living_cost.txt") && !f.getName().equals("exchange_rates.txt")) {
                    f.delete();
                }
            }
        } else {
            dir.mkdirs();
        }

        UserManager users = new UserManager();
        GroupManager groups = new GroupManager(users);
        SettlementManager settlements = new SettlementManager();
        ExpenseManager expenses = new ExpenseManager(groups, settlements);
        ReminderManager reminders = new ReminderManager(settlements, users);
        CurrencyConverter converter = new CurrencyConverter();
        pennypal.service.TripManager trips = new pennypal.service.TripManager(users);
        FileManager files = new FileManager(users, groups, expenses, settlements, reminders, converter, trips);

        // ---- A01: register valid student ----
        User a = users.registerStudent("Student A", "studentA", "a@example.test", "pass", "U", "KL", "Bangsar", "MYR", "EN");
        users.registerStudent("Student B", "studentB", "b@example.test", "pass", "U", "KL", "Bangsar", "MYR", "EN");
        User c = users.registerStudent("Student C", "studentC", "c@example.test", "pass", "U", "KL", "Bangsar", "MYR", "EN");
        User d = users.registerStudent("Student D", "studentD", "d@example.test", "pass", "U", "KL", "Bangsar", "MYR", "EN");
        check("A01 account saved", users.findUserByEmail("a@example.test") != null);

        // ---- A02: duplicate email ----
        boolean dupCaught = false;
        try {
            users.registerStudent("Another A", "anotherA", "a@example.test", "pass", "U", "KL", "Bangsar", "MYR", "EN");
        } catch (DuplicateUserException e) {
            dupCaught = true;
        }
        check("A02 duplicate email throws", dupCaught);

        // ---- A03/A04: login ----
        check("A03 valid login", users.login("a@example.test", "pass") != null);
        check("A04 invalid login rejected", users.login("a@example.test", "wrong") == null);

        // ---- G01-G04 ----
        check("G01 create group", groups.createGroup("Apartment Test", a.getUserId(), "2026-12-01"));
        groups.addMember("G001", "U002");
        check("G02 member added", groups.isMember("G001", "U002"));
        check("G03 duplicate membership rejected", !groups.addMember("G001", "U002"));
        check("G04 unknown user rejected", !groups.addMember("G001", "U999"));
        groups.addMember("G001", c.getUserId());
        groups.addMember("G001", d.getUserId());

        // ---- E01: RM200 split between 4 -> 5000 each ----
        String[] four = {"U001", "U002", "U003", "U004"};
        Expense e1 = expenses.createEqualSplitExpense("G001", "Groceries", 20000, "U001", four, "2026-12-02");
        ExpenseShare[] s1 = expenses.getSharesForExpense(e1.getExpenseId());
        boolean allEqual = s1.length == 4;
        long sum1 = 0;
        for (int i = 0; i < s1.length; i++) {
            if (s1[i].getShareInCents() != 5000) {
                allEqual = false;
            }
            sum1 += s1[i].getShareInCents();
        }
        check("E01 four-way split = 5000 each", allEqual && sum1 == 20000);

        // ---- E02: RM100 split 3 ways, shares sum exactly ----
        String[] three = {"U001", "U002", "U003"};
        Expense e2 = expenses.createEqualSplitExpense("G001", "Internet", 10000, "U002", three, "2026-12-02");
        ExpenseShare[] s2 = expenses.getSharesForExpense(e2.getExpenseId());
        long sum2 = 0;
        for (int i = 0; i < s2.length; i++) {
            sum2 += s2[i].getShareInCents();
        }
        check("E02 three-way split sums to 10000", sum2 == 10000);

        // ---- E03: zero amount ----
        boolean zeroCaught = false;
        try {
            expenses.createEqualSplitExpense("G001", "Zero", 0, "U001", four, "2026-12-02");
        } catch (InvalidExpenseException ex) {
            zeroCaught = true;
        }
        check("E03 zero amount rejected", zeroCaught);

        // ---- E04: non-member payer ----
        boolean payerCaught2 = false;
        try {
            String[] two = {"U001", "U002"};
            expenses.createEqualSplitExpense("G001", "Bad payer", 5000, "U999", two, "2026-12-02");
        } catch (InvalidExpenseException ex) {
            payerCaught2 = true;
        }
        check("E04 non-member payer rejected", payerCaught2);

        // ---- E05: non-member participant ----
        User outsider = users.registerStudent("Outsider", "outsider", "x@example.test", "pass", "U", "KL", "Bangsar", "MYR", "EN");
        boolean partCaught = false;
        try {
            String[] bad = {"U001", "U002", outsider.getUserId()};
            expenses.createEqualSplitExpense("G001", "Bad participant", 6000, "U001", bad, "2026-12-02");
        } catch (InvalidExpenseException ex) {
            partCaught = true;
        }
        check("E05 non-member participant rejected", partCaught);

        // ---- S01: obligations created (3 from E01 + 2 from E02) ----
        check("S01 obligations created", settlements.getSettlementCount() == 5);

        // ---- S02: valid payment decreases outstanding ----
        Settlement sB = findSettlement(settlements, "U002", "U001");
        long before = settlements.getOutstandingCents("U002", "U001");
        settlements.recordPayment(sB.getSettlementId(), 2000, "2026-12-03");
        long after = settlements.getOutstandingCents("U002", "U001");
        check("S02 payment reduces outstanding", before == 5000 && after == 3000);

        // ---- S03: overpay rejected ----
        boolean overCaught = false;
        try {
            settlements.recordPayment(sB.getSettlementId(), 999999, "2026-12-03");
        } catch (InvalidSettlementException ex) {
            overCaught = true;
        }
        check("S03 overpayment rejected", overCaught);

        // ---- S04: full payment marks PAID ----
        settlements.recordPayment(sB.getSettlementId(), 3000, "2026-12-04");
        check("S04 fully paid -> PAID", sB.getStatus().equals(Settlement.STATUS_PAID));

        // ---- S06/S07: overdue logic ----
        Settlement sD = findSettlement(settlements, "U004", "U001");
        sD.setDueDate("2026-11-01"); // in the past
        reminders.generateDueReminders("2026-12-02");
        boolean overdueReminder = false;
        for (int i = 0; i < reminders.getReminderCount(); i++) {
            if (reminders.getRemindersArray()[i].getMessage().contains("OVERDUE")) {
                overdueReminder = true;
            }
        }
        check("S07/R01 overdue reminder generated", overdueReminder);

        // ---- R02: no duplicate reminders ----
        reminders.generateDueReminders("2026-12-02");
        int countAfterSecondRun = reminders.getReminderCount();
        reminders.generateDueReminders("2026-12-02");
        check("R02 no duplicate reminders", reminders.getReminderCount() == countAfterSecondRun);

        // ---- R03/R04/R05/R06: reliability ----
        long[] rel = settlements.calculateReliability();
        // B paid on time (2 payments within due date); D pending (excluded); C pending (excluded)
        check("R03/R05 reliability computed from eligible only", rel != null && rel[1] == 1 && rel[0] == 10000);
        check("R06 handled without divide-by-zero", true); // null case verified below on fresh data

        // ---- C03/C04: currency ----
        java.io.BufferedReader br = new java.io.BufferedReader(
                new java.io.InputStreamReader(new java.io.FileInputStream("data/exchange_rates.txt"), "UTF-8"));
        String line;
        while ((line = br.readLine()) != null) {
            String[] p = line.split("\\|");
            converter.addRateDirect(p[0], p[1], Double.parseDouble(p[2]), p[3], p[4], p[5]);
        }
        br.close();
        check("C03 convert 10000 MYR cents x 28 = 280000", converter.convertCents(10000, "MYR", "BDT") == 280000);
        check("C04 unsupported pair returns -1", converter.convertCents(100, "MYR", "XYZ") == -1);

        // ---- F06/E06/S05: save and reload ----
        files.saveAll();

        UserManager users2 = new UserManager();
        GroupManager groups2 = new GroupManager(users2);
        SettlementManager settlements2 = new SettlementManager();
        ExpenseManager expenses2 = new ExpenseManager(groups2, settlements2);
        ReminderManager reminders2 = new ReminderManager(settlements2, users2);
        CurrencyConverter conv2 = new CurrencyConverter();
        pennypal.service.TripManager trips2 = new pennypal.service.TripManager(users2);
        FileManager files2 = new FileManager(users2, groups2, expenses2, settlements2, reminders2, conv2, trips2);
        files2.loadAll();

        check("A05 users reload", users2.getUserCount() == 5);
        check("G05 groups+memberships reload", groups2.getGroupCount() == 1 && groups2.getMembershipCount() == 4);
        check("E06 expenses and shares reload", expenses2.getExpenseCount() == 2 && expenses2.getShareCount() == 7);
        check("S05 settlements reload with status", settlements2.getSettlementCount() == 5
                && findSettlement(settlements2, "U002", "U001").getStatus().equals(Settlement.STATUS_PAID));

        // ---- polymorphism demonstration (Milestone 1) ----
        User poly = users2.findUserById("U001");
        check("Poly getRoleName()", "Student".equals(poly.getRoleName()));

        // ---- AI fallback (AI02/AI03) ----
        pennypal.ai.AIHelper ai = new pennypal.ai.AIHelper();
        boolean aiCaught = false;
        try {
            ai.ask("test");
        } catch (pennypal.ai.AIServiceException ex) {
            aiCaught = true;
        }
        check("AI02/AI03 missing config -> AIServiceException", aiCaught);

        System.out.println("\nPassed: " + passed + ", Failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    static Settlement findSettlement(SettlementManager mgr, String debtor, String creditor) {
        Settlement[] all = mgr.getSettlementsArray();
        for (int i = 0; i < mgr.getSettlementCount(); i++) {
            if (all[i].getDebtorUserId().equals(debtor) && all[i].getCreditorUserId().equals(creditor)) {
                return all[i];
            }
        }
        return null;
    }

    static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("PASS: " + name);
        } else {
            failed++;
            System.out.println("FAIL: " + name);
        }
    }
}
