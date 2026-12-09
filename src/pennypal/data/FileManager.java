package pennypal.data;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import pennypal.model.Admin;
import pennypal.model.Expense;
import pennypal.model.ExpenseGroup;
import pennypal.model.LivingCostProfile;
import pennypal.model.Reminder;
import pennypal.model.Settlement;
import pennypal.model.Student;
import pennypal.model.User;
import pennypal.service.CurrencyConverter;
import pennypal.service.ExpenseManager;
import pennypal.service.GroupManager;
import pennypal.service.ReminderManager;
import pennypal.service.SettlementManager;
import pennypal.service.UserManager;

/**
 * Loads and saves every text data file into the managers' plain arrays
 * and counters. Malformed lines are skipped with a printed warning.
 * Files are created automatically when missing.
 */
public class FileManager {

    private static final String DATA_DIR = "data";

    private UserManager userManager;
    private GroupManager groupManager;
    private ExpenseManager expenseManager;
    private SettlementManager settlementManager;
    private ReminderManager reminderManager;
    private CurrencyConverter currencyConverter;

    private pennypal.service.TripManager tripManager;

    public FileManager(UserManager userManager, GroupManager groupManager,
                       ExpenseManager expenseManager, SettlementManager settlementManager,
                       ReminderManager reminderManager, CurrencyConverter currencyConverter,
                       pennypal.service.TripManager tripManager) {
        this.userManager = userManager;
        this.groupManager = groupManager;
        this.expenseManager = expenseManager;
        this.settlementManager = settlementManager;
        this.reminderManager = reminderManager;
        this.currencyConverter = currencyConverter;
        this.tripManager = tripManager;
    }

    // ------------------------------------------------------------------
    // low-level helpers
    // ------------------------------------------------------------------

    private BufferedReader openReader(String fileName) throws IOException {
        File file = new File(DATA_DIR, fileName);
        if (!file.exists()) {
            file.getParentFile().mkdirs();
            file.createNewFile();
            return null; // treat a just-created file as empty
        }
        return new BufferedReader(new FileReader(file, StandardCharsets.UTF_8));
    }

    private BufferedWriter openWriter(String fileName, boolean append) throws IOException {
        File file = new File(DATA_DIR, fileName);
        file.getParentFile().mkdirs();
        return new BufferedWriter(new FileWriter(file, StandardCharsets.UTF_8, append));
    }

    /** Splits a line on '|' into at most limit parts. Returns null when malformed. */
    private static String[] splitLine(String line, int limit) {
        if (line == null || line.isEmpty()) {
            return null;
        }
        // count parts
        int parts = 1;
        for (int i = 0; i < line.length(); i++) {
            if (line.charAt(i) == '|') {
                parts++;
            }
        }
        if (parts < limit) {
            return null;
        }
        String[] result = new String[limit];
        int index = 0;
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '|' && index < limit - 1) {
                result[index] = current.toString();
                index++;
                current = new StringBuilder();
            } else {
                current.append(c);
            }
        }
        result[index] = current.toString();
        return result;
    }

    private static void warn(String fileName, int lineNo, String line) {
        System.out.println("Warning: skipping malformed line " + lineNo + " in "
                + fileName + ": " + line);
    }

    // ------------------------------------------------------------------
    // users
    // ------------------------------------------------------------------

    public void loadUsers() throws IOException {
        BufferedReader reader = openReader("users.txt");
        if (reader == null) {
            return;
        }
        String line;
        int lineNo = 0;
        int maxNumber = 0;
        while ((line = reader.readLine()) != null) {
            lineNo++;
            String[] p = splitLine(line, 11);
            if (p == null) {
                // accept old 10-field format (no username)
                String[] old = splitLine(line, 10);
                if (old != null) {
                    if (old[1].equals("STUDENT")) {
                        userManager.addUserDirect(new Student(old[0], old[2], old[3], old[4],
                                old[2].replaceAll("\\s+", "").toLowerCase(), old[5], old[6], old[7], old[8], old[9]));
                    } else if (old[1].equals("ADMIN")) {
                        userManager.addUserDirect(new Admin(old[0], old[2], old[3], old[4], "standard"));
                    } else {
                        warn("users.txt", lineNo, line);
                    }
                    try {
                        int num = Integer.parseInt(old[0].substring(1));
                        if (num >= maxNumber) {
                            maxNumber = num + 1;
                        }
                    } catch (Exception ignored) {
                    }
                    continue;
                }
                warn("users.txt", lineNo, line);
                continue;
            }
            try {
                if (p[1].equals("STUDENT")) {
                    userManager.addUserDirect(new Student(p[0], p[2], p[3], p[4],
                            p[5], p[6], p[7], p[8], p[9], p[10]));
                } else if (p[1].equals("ADMIN")) {
                    userManager.addUserDirect(new Admin(p[0], p[2], p[3], p[4], "standard"));
                } else {
                    warn("users.txt", lineNo, line);
                    continue;
                }
                int num = Integer.parseInt(p[0].substring(1));
                if (num >= maxNumber) {
                    maxNumber = num + 1;
                }
            } catch (Exception e) {
                warn("users.txt", lineNo, line);
            }
        }
        reader.close();
        userManager.setNextUserNumber(maxNumber);
    }

    public void saveUsers() throws IOException {
        BufferedWriter writer = openWriter("users.txt", false);
        User[] users = userManager.getUsersArray();
        int count = userManager.getUserCount();
        for (int i = 0; i < count; i++) {
            User u = users[i];
            if (u instanceof Student) {
                Student s = (Student) u;
                writer.write(String.join("|",
                        u.getUserId(), "STUDENT", u.getFullName(), u.getEmail(), u.getPasswordHash(),
                        nz(s.getUsername()), nz(s.getUniversity()), nz(s.getCity()), nz(s.getResidentialArea()),
                        nz(s.getHomeCurrency()), nz(s.getPreferredLanguage())));
                writer.newLine();
            } else if (u instanceof Admin) {
                writer.write(String.join("|",
                        u.getUserId(), "ADMIN", u.getFullName(), u.getEmail(), u.getPasswordHash(),
                        "-", "-", "-", "-", "-"));
                writer.newLine();
            }
        }
        writer.close();
    }

    private static String nz(String s) {
        return s == null || s.isEmpty() ? "-" : s;
    }

    private static String denz(String s) {
        return (s == null || s.equals("-")) ? "" : s;
    }

    // ------------------------------------------------------------------
    // groups + memberships
    // ------------------------------------------------------------------

    public void loadGroups() throws IOException {
        BufferedReader reader = openReader("groups.txt");
        if (reader == null) {
            return;
        }
        String line;
        int lineNo = 0;
        int maxNumber = 0;
        while ((line = reader.readLine()) != null) {
            lineNo++;
            String[] p = splitLine(line, 6);
            if (p == null) {
                // accept old 4-field format (no join code/password)
                String[] old = splitLine(line, 4);
                if (old != null) {
                    groupManager.addGroupDirect(new ExpenseGroup(old[0], old[1], old[2], old[3]));
                    try {
                        int num = Integer.parseInt(old[0].substring(1));
                        if (num >= maxNumber) {
                            maxNumber = num + 1;
                        }
                    } catch (Exception ignored) {
                    }
                    continue;
                }
                warn("groups.txt", lineNo, line);
                continue;
            }
            groupManager.addGroupDirect(new ExpenseGroup(p[0], p[1], p[2], p[3],
                    denz(p[4]), denz(p[5])));
            try {
                int num = Integer.parseInt(p[0].substring(1));
                if (num >= maxNumber) {
                    maxNumber = num + 1;
                }
            } catch (Exception ignored) {
            }
        }
        reader.close();
        groupManager.setNextGroupNumber(maxNumber);
    }

    public void saveGroups() throws IOException {
        BufferedWriter writer = openWriter("groups.txt", false);
        ExpenseGroup[] groups = groupManager.getGroupsArray();
        int count = groupManager.getGroupCount();
        for (int i = 0; i < count; i++) {
            ExpenseGroup g = groups[i];
            writer.write(g.getGroupId() + "|" + g.getGroupName() + "|"
                    + g.getCreatedByUserId() + "|" + g.getCreatedDate()
                    + "|" + nz(g.getJoinCode()) + "|" + nz(g.getJoinPassword()));
            writer.newLine();
        }
        writer.close();
    }

    public void loadMemberships() throws IOException {
        BufferedReader reader = openReader("memberships.txt");
        if (reader == null) {
            return;
        }
        String line;
        int lineNo = 0;
        while ((line = reader.readLine()) != null) {
            lineNo++;
            String[] p = splitLine(line, 4);
            if (p == null) {
                warn("memberships.txt", lineNo, line);
                continue;
            }
            groupManager.addMembershipDirect(p[0], p[1], p[2]);
        }
        reader.close();
    }

    public void saveMemberships() throws IOException {
        BufferedWriter writer = openWriter("memberships.txt", false);
        String[] groupIds = groupManager.getMemberGroupIds();
        String[] userIds = groupManager.getMemberUserIds();
        String[] joined = groupManager.getMemberJoinedDates();
        int count = groupManager.getMembershipCount();
        for (int i = 0; i < count; i++) {
            writer.write(groupIds[i] + "|" + userIds[i] + "|" + nz(joined[i]) + "|ACTIVE");
            writer.newLine();
        }
        writer.close();
    }

    // ------------------------------------------------------------------
    // expenses + shares
    // ------------------------------------------------------------------

    public void loadExpenses() throws IOException {
        BufferedReader reader = openReader("expenses.txt");
        if (reader == null) {
            return;
        }
        String line;
        int lineNo = 0;
        int maxNumber = 0;
        while ((line = reader.readLine()) != null) {
            lineNo++;
            String[] p = splitLine(line, 7);
            if (p == null) {
                warn("expenses.txt", lineNo, line);
                continue;
            }
            try {
                expenseManager.addExpenseDirect(new Expense(p[0], p[1], p[2],
                        Long.parseLong(p[3]), p[4], p[5], p[6]));
                int num = Integer.parseInt(p[0].substring(1));
                if (num >= maxNumber) {
                    maxNumber = num + 1;
                }
            } catch (Exception e) {
                warn("expenses.txt", lineNo, line);
            }
        }
        reader.close();
        expenseManager.setNextExpenseNumber(maxNumber);
    }

    public void saveExpenses() throws IOException {
        BufferedWriter writer = openWriter("expenses.txt", false);
        Expense[] expenses = expenseManager.getExpensesArray();
        int count = expenseManager.getExpenseCount();
        for (int i = 0; i < count; i++) {
            Expense e = expenses[i];
            writer.write(e.getExpenseId() + "|" + e.getGroupId() + "|" + e.getDescription()
                    + "|" + e.getTotalCents() + "|" + e.getCurrency()
                    + "|" + e.getPayerUserId() + "|" + e.getExpenseDate());
            writer.newLine();
        }
        writer.close();
    }

    public void loadExpenseShares() throws IOException {
        BufferedReader reader = openReader("expense_shares.txt");
        if (reader == null) {
            return;
        }
        String line;
        int lineNo = 0;
        while ((line = reader.readLine()) != null) {
            lineNo++;
            String[] p = splitLine(line, 3);
            if (p == null) {
                warn("expense_shares.txt", lineNo, line);
                continue;
            }
            try {
                expenseManager.addShareDirect(
                        new pennypal.model.ExpenseShare(p[0], p[1], Long.parseLong(p[2])));
            } catch (Exception e) {
                warn("expense_shares.txt", lineNo, line);
            }
        }
        reader.close();
    }

    public void saveExpenseShares() throws IOException {
        BufferedWriter writer = openWriter("expense_shares.txt", false);
        pennypal.model.ExpenseShare[] shares = expenseManager.getSharesArray();
        int count = expenseManager.getShareCount();
        for (int i = 0; i < count; i++) {
            writer.write(shares[i].getExpenseId() + "|" + shares[i].getParticipantUserId()
                    + "|" + shares[i].getShareInCents());
            writer.newLine();
        }
        writer.close();
    }

    // ------------------------------------------------------------------
    // settlements
    // ------------------------------------------------------------------

    public void loadSettlements() throws IOException {
        BufferedReader reader = openReader("settlements.txt");
        if (reader == null) {
            return;
        }
        String line;
        int lineNo = 0;
        int maxNumber = 0;
        while ((line = reader.readLine()) != null) {
            lineNo++;
            String[] p = splitLine(line, 8);
            if (p == null) {
                warn("settlements.txt", lineNo, line);
                continue;
            }
            try {
                Settlement loaded = new Settlement(p[0], p[1], p[2], p[3],
                        Long.parseLong(p[4]), p[5], p[6], denz(p[7]));
                if (p.length > 8) {
                    loaded.setReceiptName(denz(p[8]));
                }
                settlementManager.addSettlementDirect(loaded);
                int num = Integer.parseInt(p[0].substring(2));
                if (num >= maxNumber) {
                    maxNumber = num + 1;
                }
            } catch (Exception e) {
                warn("settlements.txt", lineNo, line);
            }
        }
        reader.close();
        settlementManager.setNextSettlementNumber(maxNumber);
    }

    public void saveSettlements() throws IOException {
        BufferedWriter writer = openWriter("settlements.txt", false);
        Settlement[] all = settlementManager.getSettlementsArray();
        int count = settlementManager.getSettlementCount();
        for (int i = 0; i < count; i++) {
            Settlement s = all[i];
            writer.write(s.getSettlementId() + "|" + s.getExpenseId() + "|" + s.getDebtorUserId()
                    + "|" + s.getCreditorUserId() + "|" + s.getAmountInCents() + "|"
                    + s.getDueDate() + "|" + s.getStatus() + "|" + nz(s.getPaidDate())
                    + "|" + nz(s.getReceiptName()));
            writer.newLine();
        }
        writer.close();
    }

    // ------------------------------------------------------------------
    // reminders
    // ------------------------------------------------------------------

    public void loadReminders() throws IOException {
        BufferedReader reader = openReader("reminders.txt");
        if (reader == null) {
            return;
        }
        String line;
        int lineNo = 0;
        int maxNumber = 0;
        while ((line = reader.readLine()) != null) {
            lineNo++;
            String[] p = splitLine(line, 6);
            if (p == null) {
                warn("reminders.txt", lineNo, line);
                continue;
            }
            reminderManager.addReminderDirect(new Reminder(p[0], p[1], p[2], p[3], p[4], p[5]));
            try {
                int num = Integer.parseInt(p[0].substring(1));
                if (num >= maxNumber) {
                    maxNumber = num + 1;
                }
            } catch (Exception ignored) {
            }
        }
        reader.close();
        reminderManager.setNextReminderNumber(maxNumber);
    }

    public void saveReminders() throws IOException {
        BufferedWriter writer = openWriter("reminders.txt", false);
        Reminder[] all = reminderManager.getRemindersArray();
        int count = reminderManager.getReminderCount();
        for (int i = 0; i < count; i++) {
            Reminder r = all[i];
            writer.write(r.getReminderId() + "|" + r.getSettlementId() + "|" + r.getRecipientUserId()
                    + "|" + r.getMessage() + "|" + r.getReminderDate() + "|" + r.getStatus());
            writer.newLine();
        }
        writer.close();
    }

    // ------------------------------------------------------------------
    // reference data
    // ------------------------------------------------------------------

    public void loadLivingCosts() throws IOException {
        BufferedReader reader = openReader("living_cost.txt");
        if (reader == null) {
            return;
        }
        String line;
        int lineNo = 0;
        while ((line = reader.readLine()) != null) {
            lineNo++;
            String[] p = splitLine(line, 9);
            if (p == null) {
                warn("living_cost.txt", lineNo, line);
                continue;
            }
            try {
                currencyConverter.addLivingCostDirect(new LivingCostProfile(
                        p[0], p[1], p[2], p[3], Long.parseLong(p[4]), p[5], p[6], p[7], p[8]));
            } catch (Exception e) {
                warn("living_cost.txt", lineNo, line);
            }
        }
        reader.close();
    }

    public void saveLivingCosts() throws IOException {
        // reference data is maintained in the text file itself; nothing to rewrite here
    }

    public void loadExchangeRates() throws IOException {
        BufferedReader reader = openReader("exchange_rates.txt");
        if (reader == null) {
            return;
        }
        String line;
        int lineNo = 0;
        while ((line = reader.readLine()) != null) {
            lineNo++;
            String[] p = splitLine(line, 6);
            if (p == null) {
                warn("exchange_rates.txt", lineNo, line);
                continue;
            }
            try {
                currencyConverter.addRateDirect(p[0], p[1], Double.parseDouble(p[2]), p[3], p[4], p[5]);
            } catch (Exception e) {
                warn("exchange_rates.txt", lineNo, line);
            }
        }
        reader.close();
    }

    // ------------------------------------------------------------------
    // trips (Trip Mode)
    // ------------------------------------------------------------------

    public void loadTrips() throws IOException {
        BufferedReader reader = openReader("trips.txt");
        if (reader == null) {
            return;
        }
        String line;
        int lineNo = 0;
        while ((line = reader.readLine()) != null) {
            lineNo++;
            String[] p = splitLine(line, 4);
            if (p == null) {
                warn("trips.txt", lineNo, line);
                continue;
            }
            try {
                tripManager.addTripDirect(p[0], p[1], p[2], Long.parseLong(p[3]));
            } catch (Exception e) {
                warn("trips.txt", lineNo, line);
            }
        }
        reader.close();
    }

    public void saveTrips() throws IOException {
        BufferedWriter writer = openWriter("trips.txt", false);
        for (int i = 0; i < tripManager.getTripCount(); i++) {
            writer.write(tripManager.getTripId(i) + "|" + tripManager.getTripName(i)
                    + "|" + tripManager.getTripCreator(i) + "|" + tripManager.getTripBudgetCents(i));
            writer.newLine();
        }
        writer.close();
    }

    public void loadTripMembers() throws IOException {
        BufferedReader reader = openReader("trip_members.txt");
        if (reader == null) {
            return;
        }
        String line;
        int lineNo = 0;
        while ((line = reader.readLine()) != null) {
            lineNo++;
            String[] p = splitLine(line, 3);
            if (p == null) {
                warn("trip_members.txt", lineNo, line);
                continue;
            }
            try {
                tripManager.addTripMemberDirect(p[0], p[1], Long.parseLong(p[2]));
            } catch (Exception e) {
                warn("trip_members.txt", lineNo, line);
            }
        }
        reader.close();
    }

    public void saveTripMembers() throws IOException {
        BufferedWriter writer = openWriter("trip_members.txt", false);
        for (int i = 0; i < tripManager.getTripMemberCount(); i++) {
            writer.write(tripManager.getMemberTripId(i) + "|" + tripManager.getMemberUserId(i)
                    + "|" + tripManager.getMemberContributionCents(i));
            writer.newLine();
        }
        writer.close();
    }

    public void loadTripExpenses() throws IOException {
        BufferedReader reader = openReader("trip_expenses.txt");
        if (reader == null) {
            return;
        }
        String line;
        int lineNo = 0;
        while ((line = reader.readLine()) != null) {
            lineNo++;
            String[] p = splitLine(line, 5);
            if (p == null) {
                warn("trip_expenses.txt", lineNo, line);
                continue;
            }
            try {
                tripManager.addTripExpenseDirect(p[0], p[1], Long.parseLong(p[2]), p[3], p[4]);
            } catch (Exception e) {
                warn("trip_expenses.txt", lineNo, line);
            }
        }
        reader.close();
    }

    public void saveTripExpenses() throws IOException {
        BufferedWriter writer = openWriter("trip_expenses.txt", false);
        for (int i = 0; i < tripManager.getTripExpenseCount(); i++) {
            writer.write(tripManager.getExpenseTripId(i) + "|" + tripManager.getExpenseDescription(i)
                    + "|" + tripManager.getExpenseAmountCents(i) + "|" + tripManager.getExpensePayerId(i)
                    + "|" + tripManager.getExpenseDate(i));
            writer.newLine();
        }
        writer.close();
    }

    /** Loads everything, in dependency order. */
    public void loadAll() throws IOException {
        loadUsers();
        loadGroups();
        loadMemberships();
        loadExpenses();
        loadExpenseShares();
        loadSettlements();
        loadReminders();
        loadLivingCosts();
        loadExchangeRates();
        loadTrips();
        loadTripMembers();
        loadTripExpenses();
    }

    /** Saves all dynamic records. */
    public void saveAll() throws IOException {
        saveUsers();
        saveGroups();
        saveMemberships();
        saveExpenses();
        saveExpenseShares();
        saveSettlements();
        saveReminders();
        saveTrips();
        saveTripMembers();
        saveTripExpenses();
    }
}
