package pennypal.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import pennypal.ai.AIHelper;
import pennypal.data.FileManager;
import pennypal.model.Expense;
import pennypal.model.ExpenseShare;
import pennypal.model.Reminder;
import pennypal.model.Settlement;
import pennypal.model.User;
import pennypal.service.CurrencyConverter;
import pennypal.service.DateUtil;
import pennypal.service.ExpenseManager;
import pennypal.service.GroupManager;
import pennypal.service.ReminderManager;
import pennypal.service.SettlementManager;
import pennypal.service.UserManager;

/**
 * Web frontend server: serves static HTML/CSS/JS from web/ and exposes a
 * small JSON API on top of the SAME service layer used by the JavaFX UI.
 * Uses only built-in JDK classes (com.sun.net.httpserver).
 * A tiny hand-rolled JSON writer/parser keeps dependencies at zero.
 */
public class WebServer {

    private final UserManager userManager;
    private final GroupManager groupManager;
    private final ExpenseManager expenseManager;
    private final SettlementManager settlementManager;
    private final ReminderManager reminderManager;
    private final CurrencyConverter currencyConverter;
    private final FileManager fileManager;
    private final AIHelper aiHelper;
    private final pennypal.service.TripManager tripManager;

    private HttpServer server;

    public WebServer(UserManager userManager, GroupManager groupManager,
                     ExpenseManager expenseManager, SettlementManager settlementManager,
                     ReminderManager reminderManager, CurrencyConverter currencyConverter,
                     FileManager fileManager, AIHelper aiHelper,
                     pennypal.service.TripManager tripManager) {
        this.userManager = userManager;
        this.groupManager = groupManager;
        this.expenseManager = expenseManager;
        this.settlementManager = settlementManager;
        this.reminderManager = reminderManager;
        this.currencyConverter = currencyConverter;
        this.fileManager = fileManager;
        this.aiHelper = aiHelper;
        this.tripManager = tripManager;
    }

    public void start(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", this::route);
        server.setExecutor(null); // default single-threaded executor is fine for a class demo
        server.start();
        System.out.println("PennyPal web UI running at http://localhost:" + port);
    }

    // ------------------------------------------------------------------
    // routing
    // ------------------------------------------------------------------

    private void route(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();

        try {
            if (path.startsWith("/api/")) {
                handleApi(ex, path, method);
                return;
            }
            // static files from web/
            if (path.equals("/")) {
                path = "/index.html";
            }
            serveStatic(ex, path);
        } catch (Exception e) {
            sendJson(ex, 500, "{\"error\":\"Server error: " + Json.escape(e.getMessage()) + "\"}");
        }
    }

    private void handleApi(HttpExchange ex, String path, String method) throws IOException {
        String body = readBody(ex);

        switch (path) {
            case "/api/login": {
                String email = Json.getString(body, "email");
                String password = Json.getString(body, "password");
                User user = userManager.login(email, password);
                if (user == null) {
                    sendJson(ex, 401, "{\"error\":\"Invalid email or password.\"}");
                    return;
                }
                String displayName = user.getFullName();
                if (user instanceof pennypal.model.Student) {
                    String uname = ((pennypal.model.Student) user).getUsername();
                    if (uname != null && !uname.isEmpty()) {
                        displayName = uname;
                    }
                }
                sendJson(ex, 200, "{\"userId\":\"" + user.getUserId()
                        + "\",\"name\":\"" + Json.escape(user.getFullName())
                        + "\",\"username\":\"" + Json.escape(displayName)
                        + "\",\"role\":\"" + user.getRoleName() + "\"}");
                return;
            }
            case "/api/register": {
                try {
                    User user = userManager.registerStudent(
                            Json.getString(body, "name"),
                            Json.getString(body, "username"),
                            Json.getString(body, "email"),
                            Json.getString(body, "password"),
                            Json.getString(body, "university"),
                            Json.getString(body, "city"),
                            Json.getString(body, "area"),
                            Json.getString(body, "currency"),
                            Json.getString(body, "language"));
                    fileManager.saveUsers();
                    sendJson(ex, 200, "{\"userId\":\"" + user.getUserId()
                            + "\",\"name\":\"" + Json.escape(user.getFullName()) + "\"}");
                } catch (Exception e) {
                    sendJson(ex, 400, "{\"error\":\"" + Json.escape(e.getMessage()) + "\"}");
                }
                return;
            }
            case "/api/dashboard": {
                String userId = Json.getString(body, "userId");
                sendJson(ex, 200, buildDashboardJson(userId));
                return;
            }
            case "/api/group": {
                String groupId = Json.getString(body, "groupId");
                String userId = Json.getString(body, "userId");
                if (!groupManager.isMember(groupId, userId)) {
                    sendJson(ex, 403, "{\"error\":\"Access denied: not a member of this group.\"}");
                    return;
                }
                sendJson(ex, 200, buildGroupJson(groupId));
                return;
            }
            case "/api/expense": {
                try {
                    String groupId = Json.getString(body, "groupId");
                    String userId = Json.getString(body, "userId");
                    if (!groupManager.isMember(groupId, userId)) {
                        sendJson(ex, 403, "{\"error\":\"Access denied.\"}");
                        return;
                    }
                    double amount = Double.parseDouble(Json.getString(body, "amount"));
                    long cents = Math.round(amount * 100);
                    String participantsRaw = Json.getString(body, "participants");
                    String[] participants = participantsRaw.split(",");
                    expenseManager.createEqualSplitExpense(groupId,
                            Json.getString(body, "description"), cents,
                            Json.getString(body, "payerId"), participants, DateUtil.today());
                    fileManager.saveExpenses();
                    fileManager.saveExpenseShares();
                    fileManager.saveSettlements();
                    sendJson(ex, 200, "{\"ok\":true}");
                } catch (Exception e) {
                    sendJson(ex, 400, "{\"error\":\"" + Json.escape(e.getMessage()) + "\"}");
                }
                return;
            }
            case "/api/member": {
                boolean ok = groupManager.addMember(Json.getString(body, "groupId"),
                        Json.getString(body, "userId"));
                if (ok) {
                    try {
                        fileManager.saveMemberships();
                    } catch (IOException ignored) {
                    }
                    sendJson(ex, 200, "{\"ok\":true}");
                } else {
                    sendJson(ex, 400, "{\"error\":\"Could not add member (unknown user or already a member).\"}");
                }
                return;
            }
            case "/api/pay": {
                try {
                    settlementManager.recordPayment(Json.getString(body, "settlementId"),
                            Math.round(Double.parseDouble(Json.getString(body, "amount")) * 100),
                            DateUtil.today(),
                            Json.getString(body, "receiptName"));
                    fileManager.saveSettlements();
                    sendJson(ex, 200, "{\"ok\":true}");
                } catch (Exception e) {
                    sendJson(ex, 400, "{\"error\":\"" + Json.escape(e.getMessage()) + "\"}");
                }
                return;
            }
            case "/api/receipt-upload": {
                // stores the uploaded receipt file under data/receipts/<settlementId>_<filename>
                String settlementId = Json.getString(body, "settlementId");
                String fileName = Json.getString(body, "fileName").replaceAll("[^A-Za-z0-9._-]", "_");
                String content = Json.getString(body, "content"); // base64 from the browser
                if (fileName.isEmpty() || content.isEmpty()) {
                    sendJson(ex, 400, "{\"error\":\"Missing file.\"}");
                    return;
                }
                try {
                    byte[] bytes = java.util.Base64.getDecoder().decode(content);
                    java.io.File dir = new java.io.File("data/receipts");
                    dir.mkdirs();
                    java.nio.file.Files.write(
                            new java.io.File(dir, settlementId + "_" + fileName).toPath(), bytes);
                    sendJson(ex, 200, "{\"ok\":true,\"receiptName\":\"" + Json.escape(fileName) + "\"}");
                } catch (Exception e) {
                    sendJson(ex, 400, "{\"error\":\"Could not store receipt: "
                            + Json.escape(e.getMessage()) + "\"}");
                }
                return;
            }
            case "/api/ai": {
                try {
                    String groupId = Json.getString(body, "groupId");
                    pennypal.model.ExpenseGroup group = groupManager.findGroupById(groupId);
                    if (group == null || !groupManager.isMember(groupId, Json.getString(body, "userId"))) {
                        sendJson(ex, 403, "{\"error\":\"Access denied.\"}");
                        return;
                    }
                    // Java calculates the summary from real records (doc 07 rule)
                    Expense[] groupExpenses = expenseManager.getExpensesForGroup(groupId);
                    long totalCents = 0;
                    String[] categoryNames = {"Food", "Rent", "Utilities", "Transport", "Other"};
                    long[] categoryTotals = new long[categoryNames.length];
                    for (int i = 0; i < groupExpenses.length; i++) {
                        long cents = groupExpenses[i].getTotalCents();
                        totalCents += cents;
                        String d = groupExpenses[i].getDescription().toLowerCase();
                        int cat = 4;
                        if (d.contains("grocer") || d.contains("food") || d.contains("meal")) {
                            cat = 0;
                        } else if (d.contains("rent")) {
                            cat = 1;
                        } else if (d.contains("electric") || d.contains("water") || d.contains("internet")
                                || d.contains("wifi")) {
                            cat = 2;
                        } else if (d.contains("bus") || d.contains("grab") || d.contains("transport")
                                || d.contains("fuel")) {
                            cat = 3;
                        }
                        categoryTotals[cat] += cents;
                    }
                    String[] categoryStrings = new String[categoryNames.length];
                    for (int i = 0; i < categoryNames.length; i++) {
                        categoryStrings[i] = ExpenseManager.centsToString(categoryTotals[i]);
                    }
                    String prompt = AIHelper.buildInsightsPrompt(group.getGroupName(),
                            "Current period", ExpenseManager.centsToString(totalCents), "0.00",
                            categoryNames, categoryStrings, "MYR");
                    String reply = aiHelper.ask(prompt);
                    aiHelper.logResponse(Json.getString(body, "userId"), "AI_INSIGHTS",
                            "Group summary for " + group.getGroupName(), reply);
                    sendJson(ex, 200, "{\"reply\":\"" + Json.escape(reply) + "\"}");
                } catch (Exception e) {
                    sendJson(ex, 503, "{\"error\":\"AI insights are temporarily unavailable. "
                            + "All other features still work.\"}");
                }
                return;
            }
            case "/api/convert": {
                try {
                    long cents = Math.round(Double.parseDouble(Json.getString(body, "amount")) * 100);
                    String from = Json.getString(body, "from");
                    String to = Json.getString(body, "to");
                    long result = currencyConverter.convertCents(cents, from, to);
                    if (result < 0) {
                        sendJson(ex, 400, "{\"error\":\"Unsupported currency pair.\"}");
                        return;
                    }
                    sendJson(ex, 200, "{\"result\":\"" + ExpenseManager.centsToString(result)
                            + "\",\"meta\":\"" + Json.escape(currencyConverter.getRateMetadata(from, to)) + "\"}");
                } catch (Exception e) {
                    sendJson(ex, 400, "{\"error\":\"Invalid amount.\"}");
                }
                return;
            }
            case "/api/livingcost": {
                String area = Json.getString(body, "area");
                sendJson(ex, 200, buildLivingCostJson(area));
                return;
            }
            case "/api/profile-view": {
                User user = userManager.findUserById(Json.getString(body, "userId"));
                if (user == null) {
                    sendJson(ex, 404, "{\"error\":\"User not found.\"}");
                    return;
                }
                StringBuilder pb = new StringBuilder();
                pb.append("{\"name\":\"").append(Json.escape(user.getFullName())).append("\"");
                if (user instanceof pennypal.model.Student) {
                    pennypal.model.Student s = (pennypal.model.Student) user;
                    pb.append(",\"university\":\"").append(Json.escape(s.getUniversity()))
                            .append("\",\"city\":\"").append(Json.escape(s.getCity()))
                            .append("\",\"area\":\"").append(Json.escape(s.getResidentialArea()))
                            .append("\",\"currency\":\"").append(Json.escape(s.getHomeCurrency()))
                            .append("\",\"language\":\"").append(Json.escape(s.getPreferredLanguage())).append("\"");
                }
                pb.append("}");
                sendJson(ex, 200, pb.toString());
                return;
            }
            case "/api/profile": {
                try {
                    User user = userManager.findUserById(Json.getString(body, "userId"));
                    if (!(user instanceof pennypal.model.Student)) {
                        sendJson(ex, 403, "{\"error\":\"Profile editing is for student accounts.\"}");
                        return;
                    }
                    pennypal.model.Student s = (pennypal.model.Student) user;
                    String fullName = Json.getString(body, "name");
                    if (fullName == null || fullName.trim().isEmpty()) {
                        sendJson(ex, 400, "{\"error\":\"Full name cannot be empty.\"}");
                        return;
                    }
                    s.setFullName(fullName.trim());
                    s.setUniversity(Json.getString(body, "university"));
                    s.setCity(Json.getString(body, "city"));
                    s.setResidentialArea(Json.getString(body, "area"));
                    s.setHomeCurrency(Json.getString(body, "currency"));
                    s.setPreferredLanguage(Json.getString(body, "language"));
                    fileManager.saveUsers();
                    sendJson(ex, 200, "{\"ok\":true,\"name\":\"" + Json.escape(s.getFullName()) + "\"}");
                } catch (Exception e) {
                    sendJson(ex, 500, "{\"error\":\"" + Json.escape(e.getMessage()) + "\"}");
                }
                return;
            }
            case "/api/group-create": {
                String groupName = Json.getString(body, "name");
                String userId = Json.getString(body, "userId");
                boolean ok = groupManager.createGroup(groupName, userId, DateUtil.today(),
                        Json.getString(body, "password"));
                if (ok) {
                    try {
                        fileManager.saveGroups();
                        fileManager.saveMemberships();
                    } catch (IOException e) {
                        sendJson(ex, 500, "{\"error\":\"Group created in memory but file save failed.\"}");
                        return;
                    }
                    // find the just-created group (the one this user created most recently)
                    pennypal.model.ExpenseGroup mine = null;
                    pennypal.model.ExpenseGroup[] allGroups = groupManager.getGroupsArray();
                    for (int i = groupManager.getGroupCount() - 1; i >= 0; i--) {
                        if (allGroups[i].getCreatedByUserId().equals(userId)
                                && groupName.trim().equals(allGroups[i].getGroupName())) {
                            mine = allGroups[i];
                            break;
                        }
                    }
                    String code = mine == null ? "" : mine.getJoinCode();
                    sendJson(ex, 200, "{\"ok\":true,\"joinCode\":\"" + Json.escape(code) + "\"}");
                } else {
                    sendJson(ex, 400, "{\"error\":\"Group name cannot be empty or contain '|'.\"}");
                }
                return;
            }
            case "/api/group-join": {
                String error = groupManager.joinGroupByCode(
                        Json.getString(body, "joinCode"),
                        Json.getString(body, "password"),
                        Json.getString(body, "userId"));
                if (error == null) {
                    try {
                        fileManager.saveMemberships();
                    } catch (IOException ignored) {
                    }
                    sendJson(ex, 200, "{\"ok\":true}");
                } else {
                    sendJson(ex, 400, "{\"error\":\"" + Json.escape(error) + "\"}");
                }
                return;
            }
            case "/api/trips": {
                String userId = Json.getString(body, "userId");
                sendJson(ex, 200, buildTripsJson(userId));
                return;
            }
            case "/api/trip-create": {
                try {
                    double budget = Double.parseDouble(Json.getString(body, "budget"));
                    boolean ok = tripManager.createTrip(Json.getString(body, "name"),
                            Json.getString(body, "userId"), Math.round(budget * 100));
                    if (ok) {
                        fileManager.saveTrips();
                        fileManager.saveTripMembers();
                        sendJson(ex, 200, "{\"ok\":true}");
                    } else {
                        sendJson(ex, 400, "{\"error\":\"Trip name and a positive budget are required.\"}");
                    }
                } catch (NumberFormatException e) {
                    sendJson(ex, 400, "{\"error\":\"Enter a valid budget amount.\"}");
                }
                return;
            }
            case "/api/trip-add-member": {
                boolean ok = tripManager.addTripMember(Json.getString(body, "tripId"),
                        Json.getString(body, "userId"));
                if (ok) {
                    try {
                        fileManager.saveTripMembers();
                    } catch (IOException ignored) {
                    }
                    sendJson(ex, 200, "{\"ok\":true}");
                } else {
                    sendJson(ex, 400, "{\"error\":\"Could not add member (unknown user or already in trip).\"}");
                }
                return;
            }
            case "/api/trip-contribute": {
                try {
                    double amount = Double.parseDouble(Json.getString(body, "amount"));
                    boolean ok = tripManager.addContribution(Json.getString(body, "tripId"),
                            Json.getString(body, "userId"), Math.round(amount * 100));
                    if (ok) {
                        fileManager.saveTripMembers();
                        sendJson(ex, 200, "{\"ok\":true}");
                    } else {
                        sendJson(ex, 400, "{\"error\":\"You must be a trip member and the amount must be positive.\"}");
                    }
                } catch (NumberFormatException e) {
                    sendJson(ex, 400, "{\"error\":\"Enter a valid amount.\"}");
                }
                return;
            }
            case "/api/trip-expense": {
                try {
                    double amount = Double.parseDouble(Json.getString(body, "amount"));
                    boolean ok = tripManager.addTripExpense(Json.getString(body, "tripId"),
                            Json.getString(body, "description"), Math.round(amount * 100),
                            Json.getString(body, "userId"), DateUtil.today());
                    if (ok) {
                        fileManager.saveTripExpenses();
                        sendJson(ex, 200, "{\"ok\":true}");
                    } else {
                        sendJson(ex, 400, "{\"error\":\"Invalid expense, not a trip member, or the trip budget would be exceeded.\"}");
                    }
                } catch (NumberFormatException e) {
                    sendJson(ex, 400, "{\"error\":\"Enter a valid amount.\"}");
                }
                return;
            }
            case "/api/analytics": {
                String userId = Json.getString(body, "userId");
                sendJson(ex, 200, buildAnalyticsJson(userId));
                return;
            }
            case "/api/admin-overview": {
                User requester = userManager.findUserById(Json.getString(body, "userId"));
                if (!(requester instanceof pennypal.model.Admin)) {
                    sendJson(ex, 403, "{\"error\":\"Admin access required.\"}");
                    return;
                }
                sendJson(ex, 200, buildAdminOverviewJson());
                return;
            }
                        case "/api/admin-area-save": {
                if (!isAdmin(ex, Json.getString(body, "userId"))) return;
                if (Json.getString(body, "category").trim().isEmpty()) {
                    sendJson(ex, 400, "{\"error\":\"Category is required (e.g. FOOD, RENT, UTILITIES, TRANSPORT).\"}");
                    return;
                }
                if (Json.getString(body, "amount").trim().isEmpty()) {
                    sendJson(ex, 400, "{\"error\":\"Amount is required (monthly RM, e.g. 650.00).\"}");
                    return;
                }
    if (!isAdmin(ex, Json.getString(body, "userId"))) return;
                String uni = Json.getString(body, "university");
                String city = Json.getString(body, "city");
                if (uni.isEmpty() || city.isEmpty()) {
                    // inherit from an existing row of the same area when omitted
                    pennypal.model.LivingCostProfile[] existing = currencyConverter.getLivingCostsForArea(
                            Json.getString(body, "area"));
                    if (existing.length > 0) {
                        if (uni.isEmpty()) uni = existing[0].getUniversity();
                        if (city.isEmpty()) city = existing[0].getCity();
                    }
                }
                String err = currencyConverter.upsertLivingCost(
                        uni,
                        city,
                        Json.getString(body, "area"),
                        Json.getString(body, "category"),
                        Math.round(Double.parseDouble(Json.getString(body, "amount")) * 100),
                        Json.getString(body, "currency"),
                        Json.getString(body, "source").isEmpty() ? "Admin entry" : Json.getString(body, "source"),
                        DateUtil.today(),
                        pennypal.model.LivingCostProfile.TYPE_RESEARCHED);
                if (err == null) {
                    saveAreasSafe();
                    sendJson(ex, 200, "{\"ok\":true}");
                } else {
                    sendJson(ex, 400, "{\"error\":\"" + Json.escape(err) + "\"}");
                }
                return;
            }
            case "/api/admin-area-delete": {
                if (!isAdmin(ex, Json.getString(body, "userId"))) return;
                int removed = currencyConverter.deleteLivingCostArea(Json.getString(body, "area"));
                if (removed > 0) {
                    saveAreasSafe();
                    sendJson(ex, 200, "{\"ok\":true,\"removed\":" + removed + "}");
                } else {
                    sendJson(ex, 400, "{\"error\":\"No reference rows found for that area.\"}");
                }
                return;
            }
                        case "/api/admin-rate-save": {
                if (!isAdmin(ex, Json.getString(body, "userId"))) return;
                if (Json.getString(body, "rate").trim().isEmpty()) {
                    sendJson(ex, 400, "{\"error\":\"Rate is required (e.g. 28.0).\"}");
                    return;
                }
    if (!isAdmin(ex, Json.getString(body, "userId"))) return;
                String err = currencyConverter.upsertRate(
                        Json.getString(body, "from"), Json.getString(body, "to"),
                        Double.parseDouble(Json.getString(body, "rate")),
                        Json.getString(body, "source").isEmpty() ? "Admin entry" : Json.getString(body, "source"),
                        DateUtil.today(), "ADMIN_ENTRY");
                if (err == null) {
                    saveRatesSafe();
                    sendJson(ex, 200, "{\"ok\":true}");
                } else {
                    sendJson(ex, 400, "{\"error\":\"" + Json.escape(err) + "\"}");
                }
                return;
            }
            case "/api/admin-rate-delete": {
                if (!isAdmin(ex, Json.getString(body, "userId"))) return;
                boolean ok = currencyConverter.deleteRate(
                        Json.getString(body, "from"), Json.getString(body, "to"));
                if (ok) {
                    saveRatesSafe();
                    sendJson(ex, 200, "{\"ok\":true}");
                } else {
                    sendJson(ex, 400, "{\"error\":\"Rate pair not found.\"}");
                }
                return;
            }
            case "/api/admin-user-delete": {
                if (!isAdmin(ex, Json.getString(body, "userId"))) return;
                String targetId = Json.getString(body, "targetUserId");
                if (targetId.equals(Json.getString(body, "userId"))) {
                    sendJson(ex, 400, "{\"error\":\"You cannot delete your own admin account.\"}");
                    return;
                }
                User target = userManager.findUserById(targetId);
                if (target == null) {
                    sendJson(ex, 400, "{\"error\":\"User not found.\"}");
                    return;
                }
                if (!(target instanceof pennypal.model.Student)) {
                    sendJson(ex, 400, "{\"error\":\"Only student accounts can be deleted.\"}");
                    return;
                }
                boolean ok = userManager.deleteUser(targetId);
                if (ok) {
                    fileManager.saveUsers();
                    sendJson(ex, 200, "{\"ok\":true}");
                } else {
                    sendJson(ex, 400, "{\"error\":\"User not found.\"}");
                }
                return;
            }
            case "/api/admin-group-delete": {
                if (!isAdmin(ex, Json.getString(body, "userId"))) return;
                boolean ok = groupManager.deleteGroup(Json.getString(body, "groupId"));
                if (ok) {
                    fileManager.saveGroups();
                    fileManager.saveMemberships();
                    sendJson(ex, 200, "{\"ok\":true}");
                } else {
                    sendJson(ex, 400, "{\"error\":\"Group not found.\"}");
                }
                return;
            }
            case "/api/chat": {
                String question = Json.getString(body, "message").toLowerCase();
                sendJson(ex, 200, "{\"reply\":\"" + Json.escape(faqAnswer(question)) + "\"}");
                return;
            }
            default:
                sendJson(ex, 404, "{\"error\":\"Unknown API endpoint.\"}");
        }
    }

    // ------------------------------------------------------------------
    // JSON builders (hand-rolled, no libraries)
    // ------------------------------------------------------------------

    private String buildDashboardJson(String userId) {
        StringBuilder sb = new StringBuilder();

        // groups
        pennypal.model.ExpenseGroup[] groups = groupManager.getGroupsForUser(userId);
        sb.append("{\"groups\":[");
        for (int i = 0; i < groups.length; i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append("{\"id\":\"").append(groups[i].getGroupId())
                    .append("\",\"name\":\"").append(Json.escape(groups[i].getGroupName())).append("\"}");
        }
        sb.append("],");

        // settlements
        Settlement[] settlements = settlementManager.getSettlementsForUser(userId);
        sb.append("\"settlements\":[");
        for (int i = 0; i < settlements.length; i++) {
            Settlement s = settlements[i];
            if (i > 0) {
                sb.append(",");
            }
            String rel = s.getDebtorUserId().equals(userId)
                    ? "You owe " + nameOf(s.getCreditorUserId())
                    : nameOf(s.getDebtorUserId()) + " owes you";
            boolean overdue = s.getStatus().equals(Settlement.STATUS_PENDING)
                    && DateUtil.compareDates(DateUtil.today(), s.getDueDate()) > 0;
            sb.append("{\"id\":\"").append(s.getSettlementId())
                    .append("\",\"rel\":\"").append(Json.escape(rel))
                    .append("\",\"amount\":\"").append(ExpenseManager.centsToString(s.getAmountInCents()))
                    .append("\",\"due\":\"").append(s.getDueDate())
                    .append("\",\"status\":\"").append(s.getStatus())
                    .append(overdue ? " (OVERDUE)" : "")
                    .append("\",\"receipt\":\"").append(Json.escape(
                            s.getReceiptName() == null ? "" : s.getReceiptName())).append("\"}");
        }
        sb.append("],");

        // reminders
        reminderManager.generateDueReminders(DateUtil.today());
        try {
            fileManager.saveReminders();
        } catch (IOException ignored) {
        }
        Reminder[] reminders = reminderManager.getRemindersForUser(userId);
        sb.append("\"reminders\":[");
        for (int i = 0; i < reminders.length; i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append("{\"message\":\"").append(Json.escape(reminders[i].getMessage())).append("\"}");
        }
        sb.append("],");

        // reliability line
        long[] rel = settlementManager.calculateReliability();
        sb.append("\"reliability\":");
        if (rel == null) {
            sb.append("\"On-time reliability: Not enough history (no eligible settled records).\"");
        } else {
            sb.append("\"On-time reliability: ").append(ExpenseManager.centsToString(rel[0]))
                    .append("% based on ").append(rel[1]).append(" eligible settled record(s).\"");
        }
        sb.append(",");

        // living-cost areas
        String[] areas = currencyConverter.getAllAreas();
        sb.append("\"areas\":[");
        for (int i = 0; i < areas.length; i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append("\"").append(Json.escape(areas[i])).append("\"");
        }
        sb.append("],");

        // registered non-members (for the add-member dropdown of every group this user is in)
        sb.append("\"nonMembers\":[");
        boolean first = true;
        User[] all = userManager.getUsersArray();
        int userTotal = userManager.getUserCount();
        for (int i = 0; i < userTotal; i++) {
            User candidate = all[i];
            boolean memberAnywhere = false;
            for (int g = 0; g < groups.length; g++) {
                if (groupManager.isMember(groups[g].getGroupId(), candidate.getUserId())) {
                    memberAnywhere = true;
                    break;
                }
            }
            if (!memberAnywhere && candidate instanceof pennypal.model.Student) {
                if (!first) {
                    sb.append(",");
                }
                first = false;
                sb.append("{\"id\":\"").append(candidate.getUserId())
                        .append("\",\"name\":\"").append(Json.escape(candidate.getFullName())).append("\"}");
            }
        }
        sb.append("]}");
        return sb.toString();
    }

    private String buildGroupJson(String groupId) {
        StringBuilder sb = new StringBuilder();
        pennypal.model.ExpenseGroup group = groupManager.findGroupById(groupId);

        String[] members = groupManager.getMemberIds(groupId);
        sb.append("{\"name\":\"").append(Json.escape(group.getGroupName()))
                .append("\",\"joinCode\":\"").append(Json.escape(group.getJoinCode()))
                .append("\",\"hasPassword\":").append(group.getJoinPassword() != null
                        && !group.getJoinPassword().isEmpty())
                .append(",\"members\":[");
        for (int i = 0; i < members.length; i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append("{\"id\":\"").append(members[i])
                    .append("\",\"name\":\"").append(Json.escape(nameOf(members[i]))).append("\"}");
        }
        sb.append("],\"expenses\":[");

        Expense[] expenses = expenseManager.getExpensesForGroup(groupId);
        for (int i = 0; i < expenses.length; i++) {
            Expense exp = expenses[i];
            if (i > 0) {
                sb.append(",");
            }
            sb.append("{\"id\":\"").append(exp.getExpenseId())
                    .append("\",\"desc\":\"").append(Json.escape(exp.getDescription()))
                    .append("\",\"amount\":\"").append(ExpenseManager.centsToString(exp.getTotalCents()))
                    .append("\",\"payer\":\"").append(Json.escape(nameOf(exp.getPayerUserId())))
                    .append("\",\"date\":\"").append(exp.getExpenseDate()).append("\",\"shares\":[");
            ExpenseShare[] shares = expenseManager.getSharesForExpense(exp.getExpenseId());
            for (int j = 0; j < shares.length; j++) {
                if (j > 0) {
                    sb.append(",");
                }
                sb.append("{\"who\":\"").append(Json.escape(nameOf(shares[j].getParticipantUserId())))
                        .append("\",\"share\":\"").append(ExpenseManager.centsToString(shares[j].getShareInCents()))
                        .append("\"}");
            }
            sb.append("]}");
        }
        sb.append("]}");
        return sb.toString();
    }

    private String buildLivingCostJson(String area) {
        StringBuilder sb = new StringBuilder();
        pennypal.model.LivingCostProfile[] rows = currencyConverter.getLivingCostsForArea(area);
        if (rows.length == 0) {
            return "{\"error\":\"No reference data available for this area.\"}";
        }
        sb.append("{\"rows\":[");
        long total = 0;
        for (int i = 0; i < rows.length; i++) {
            if (i > 0) {
                sb.append(",");
            }
            total += rows[i].getEstimatedAmountInCents();
            sb.append("{\"category\":\"").append(rows[i].getCategory())
                    .append("\",\"amount\":\"").append(ExpenseManager.centsToString(rows[i].getEstimatedAmountInCents()))
                    .append("\",\"type\":\"").append(rows[i].getDataType())
                    .append("\",\"source\":\"").append(Json.escape(rows[i].getSource()))
                    .append("\",\"updated\":\"").append(rows[i].getLastUpdated()).append("\"}");
        }
        sb.append("],\"total\":\"").append(ExpenseManager.centsToString(total)).append("\"}");
        return sb.toString();
    }

    /**
     * FAQ chatbot: keyword-matched answers about how to use PennyPal.
     * Runs fully offline in Java - no AI key needed.
     */
    private String faqAnswer(String q) {
        if (q.isEmpty()) {
            return "Please type a question, e.g. 'How do I add an expense?'";
        }
        if (q.contains("expense") && (q.contains("add") || q.contains("create") || q.contains("record"))) {
            return "To add an expense: open the Group tab, select your group, type a description "
                    + "and amount (e.g. 200.00), choose who paid, tick the participants, then click "
                    + "'Add expense'. PennyPal splits it equally in cents so every share adds up exactly.";
        }
        if (q.contains("split") || q.contains("share") || q.contains("remainder") || q.contains("round")) {
            return "PennyPal uses an equal split calculated in integer cents. If the amount cannot "
                    + "divide evenly, the leftover cents go to the first participants in a stable "
                    + "order, so the shares always sum exactly to the original amount.";
        }
        if (q.contains("group") && (q.contains("create") || q.contains("new") || q.contains("make"))) {
            return "Group creation is done by a member from the Group tab. New members can then be "
                    + "added from the 'Add member' dropdown - only registered students can join.";
        }
        if (q.contains("member") || q.contains("invite") || q.contains("add friend")) {
            return "To add a member: open the Group tab, pick the student from the 'Add member' "
                    + "dropdown and click 'Add member'. Only registered users can be added, and "
                    + "each student can only appear once per group.";
        }
        if (q.contains("pay") || q.contains("settle") || q.contains("settlement")) {
            return "To settle up: open the Settlements tab, click a settlement row to select it, "
                    + "type the amount and click 'Record payment'. You can pay partially - the "
                    + "outstanding amount updates and becomes PAID when fully settled.";
        }
        if (q.contains("owe") || q.contains("balance") || q.contains("outstanding")) {
            return "Your balances are on the Dashboard and Settlements tab. Each row shows who owes "
                    + "whom, the outstanding amount, the due date and the status "
                    + "(PENDING, PAID, or OVERDUE).";
        }
        if (q.contains("remind") || q.contains("due") || q.contains("overdue") || q.contains("late")) {
            return "Reminders appear on your Dashboard. A DUE SOON reminder is generated 3 days "
                    + "before a settlement's due date, and an OVERDUE reminder once the due date "
                    + "has passed. Duplicates are never created for the same settlement.";
        }
        if (q.contains("reliab") || q.contains("on-time") || q.contains("on time") || q.contains("history")) {
            return "Your on-time reliability percentage is shown at the bottom of the Settlements "
                    + "tab. It counts only fully settled records: paid on or before the due date "
                    + "counts as on-time. Pending and disputed records are excluded.";
        }
        if (q.contains("convert") || q.contains("currency") || q.contains("exchange") || q.contains("rate")) {
            return "The Tools tab converts currencies using locally stored reference rates. They "
                    + "are NOT live rates - the source and last-updated date are always shown.";
        }
        if (q.contains("living") || q.contains("cost of") || q.contains("estimate") || q.contains("rent price")) {
            return "The Tools tab shows cost-of-living estimates by area (food, rent, utilities, "
                    + "transport) with source and date. Sample figures are labelled SAMPLE.";
        }
        if (q.contains("register") || q.contains("sign up") || q.contains("account")) {
            return "Click 'Create an account' on the login screen. You need a name, email, password "
                    + "(min 4 characters) and your university/city/area details.";
        }
        if (q.contains("password") || q.contains("login") || q.contains("log in") || q.contains("cant log")) {
            return "Log in with your registered email and password. Demo accounts are "
                    + "studenta@example.test to studentd@example.test with password 'pass'.";
        }
        if (q.contains("ai") || q.contains("insight") || q.contains("chatbot")) {
            return "AI Insights analyses your group's spending. Java calculates the summary and the "
                    + "AI explains it. Without an API key you'll see a friendly fallback - all "
                    + "other features keep working.";
        }
        if (q.contains("save") || q.contains("data") || q.contains("file") || q.contains("persist")) {
            return "All records are saved to text files in the data/ folder after every successful "
                    + "operation and reloaded when the app starts, so nothing is lost on restart.";
        }
        if (q.contains("hello") || q.contains("hi") || q.contains("hey")) {
            return "Hi! I'm the PennyPal assistant. Ask me about adding expenses, splitting bills, "
                    + "settlements, reminders, currency conversion or cost-of-living estimates.";
        }
        if (q.contains("thank")) {
            return "You're welcome! Good luck with your shared budgeting.";
        }
        return "I'm not sure about that. Try asking about: adding expenses, equal split, groups, "
                + "members, payments, reminders, reliability, currency conversion, or cost-of-living "
                + "estimates.";
    }

    private String buildTripsJson(String userId) {
        StringBuilder sb = new StringBuilder();
        int[] indexes = tripManager.getTripIndexesForUser(userId);
        sb.append("{\"trips\":[");
        for (int t = 0; t < indexes.length; t++) {
            int idx = indexes[t];
            String tripId = tripManager.getTripId(idx);
            if (t > 0) {
                sb.append(",");
            }
            long budget = tripManager.getTripBudgetCents(idx);
            long spent = tripManager.totalSpentCents(tripId);
            long contributed = tripManager.totalContributedCents(tripId);
            sb.append("{\"id\":\"").append(tripId)
                    .append("\",\"name\":\"").append(Json.escape(tripManager.getTripName(idx)))
                    .append("\",\"budget\":\"").append(ExpenseManager.centsToString(budget))
                    .append("\",\"spent\":\"").append(ExpenseManager.centsToString(spent))
                    .append("\",\"contributed\":\"").append(ExpenseManager.centsToString(contributed))
                    .append("\",\"remaining\":\"").append(ExpenseManager.centsToString(budget - spent))
                    .append("\",\"fundRemaining\":\"").append(ExpenseManager.centsToString(contributed - spent))
                    .append("\",\"myContribution\":\"").append(ExpenseManager.centsToString(tripManager.getContribution(tripId, userId)))
                    .append("\",\"members\":[");
            boolean first = true;
            for (int m = 0; m < tripManager.getTripMemberCount(); m++) {
                if (tripManager.getMemberTripId(m).equals(tripId)) {
                    if (!first) {
                        sb.append(",");
                    }
                    first = false;
                    User u = userManager.findUserById(tripManager.getMemberUserId(m));
                    sb.append("{\"name\":\"").append(Json.escape(u == null ? tripManager.getMemberUserId(m) : u.getFullName()))
                            .append("\",\"contribution\":\"").append(ExpenseManager.centsToString(tripManager.getMemberContributionCents(m)))
                            .append("\"}");
                }
            }
            sb.append("],\"candidates\":[");
            first = true;
            User[] candidates = tripManager.getCandidateMembers(tripId);
            for (int c = 0; c < candidates.length; c++) {
                if (!first) {
                    sb.append(",");
                }
                first = false;
                sb.append("{\"id\":\"").append(candidates[c].getUserId())
                        .append("\",\"name\":\"").append(Json.escape(candidates[c].getFullName())).append("\"}");
            }
            sb.append("],\"expenses\":[");
            first = true;
            for (int e = 0; e < tripManager.getTripExpenseCount(); e++) {
                if (tripManager.getExpenseTripId(e).equals(tripId)) {
                    if (!first) {
                        sb.append(",");
                    }
                    first = false;
                    User payer = userManager.findUserById(tripManager.getExpensePayerId(e));
                    sb.append("{\"desc\":\"").append(Json.escape(tripManager.getExpenseDescription(e)))
                            .append("\",\"amount\":\"").append(ExpenseManager.centsToString(tripManager.getExpenseAmountCents(e)))
                            .append("\",\"payer\":\"").append(Json.escape(payer == null ? tripManager.getExpensePayerId(e) : payer.getFullName()))
                            .append("\",\"date\":\"").append(tripManager.getExpenseDate(e)).append("\"}");
                }
            }
            sb.append("]}");
        }
        sb.append("]}");
        return sb.toString();
    }

    /** Category + monthly analytics over ALL expenses in groups the user belongs to. */
    private String buildAnalyticsJson(String userId) {
        // collect group ids of the user
        pennypal.model.ExpenseGroup[] groups = groupManager.getGroupsForUser(userId);
        StringBuilder groupIdCsv = new StringBuilder();
        for (int i = 0; i < groups.length; i++) {
            if (i > 0) {
                groupIdCsv.append(",");
            }
            groupIdCsv.append(groups[i].getGroupId());
        }

        String[] categoryNames = {"Food", "Rent", "Utilities", "Transport", "Shopping", "Entertainment", "Other"};
        long[] categoryTotals = new long[categoryNames.length];
        // last 6 months (oldest first)
        String[] monthLabels = new String[6];
        long[] monthTotals = new long[6];
        java.time.LocalDate now = java.time.LocalDate.now();
        for (int m = 0; m < 6; m++) {
            java.time.LocalDate month = now.minusMonths(5 - m);
            monthLabels[m] = month.getMonth().name().substring(0, 3) + " " + String.valueOf(month.getYear()).substring(2);
        }

        Expense[] all = expenseManager.getExpensesArray();
        int count = expenseManager.getExpenseCount();
        long grandTotal = 0;
        for (int i = 0; i < count; i++) {
            Expense e = all[i];
            boolean inMyGroups = false;
            for (int g = 0; g < groups.length; g++) {
                if (e.getGroupId().equals(groups[g].getGroupId())) {
                    inMyGroups = true;
                    break;
                }
            }
            if (!inMyGroups) {
                continue;
            }
            grandTotal += e.getTotalCents();
            String d = e.getDescription().toLowerCase();
            int cat = categoryNames.length - 1;
            if (d.contains("grocer") || d.contains("food") || d.contains("meal") || d.contains("dinner")
                    || d.contains("lunch") || d.contains("breakfast") || d.contains("snack")) {
                cat = 0;
            } else if (d.contains("rent")) {
                cat = 1;
            } else if (d.contains("electric") || d.contains("water") || d.contains("internet")
                    || d.contains("wifi") || d.contains("utility")) {
                cat = 2;
            } else if (d.contains("grab") || d.contains("bus") || d.contains("transport") || d.contains("fuel")
                    || d.contains("taxi") || d.contains("train")) {
                cat = 3;
            } else if (d.contains("shop") || d.contains("cloth") || d.contains("shoes") || d.contains("mall")) {
                cat = 4;
            } else if (d.contains("movie") || d.contains("game") || d.contains("entertain") || d.contains("trip")
                    || d.contains("travel") || d.contains("holiday")) {
                cat = 5;
            }
            categoryTotals[cat] += e.getTotalCents();

            // month bucket
            try {
                int year = Integer.parseInt(e.getExpenseDate().substring(0, 4));
                int month = Integer.parseInt(e.getExpenseDate().substring(5, 7));
                java.time.LocalDate expenseMonth = java.time.LocalDate.of(year, month, 1);
                long diff = (now.getYear() - expenseMonth.getYear()) * 12 + (now.getMonthValue() - expenseMonth.getMonthValue());
                if (diff >= 0 && diff <= 5) {
                    monthTotals[5 - (int) diff] += e.getTotalCents();
                }
            } catch (Exception ignored) {
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("{\"categories\":[");
        for (int i = 0; i < categoryNames.length; i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append("{\"name\":\"").append(categoryNames[i])
                    .append("\",\"total\":\"").append(ExpenseManager.centsToString(categoryTotals[i]))
                    .append("\",\"cents\":").append(categoryTotals[i]).append("}");
        }
        sb.append("],\"months\":[");
        for (int i = 0; i < 6; i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append("{\"label\":\"").append(monthLabels[i])
                    .append("\",\"total\":\"").append(ExpenseManager.centsToString(monthTotals[i]))
                    .append("\",\"cents\":").append(monthTotals[i]).append("}");
        }
        sb.append("],\"grandTotal\":\"").append(ExpenseManager.centsToString(grandTotal)).append("\"}");
        return sb.toString();
    }

    /** Returns true and sends a 403 when the user is not an admin. */
    private boolean isAdmin(HttpExchange ex, String userId) throws IOException {
        User requester = userManager.findUserById(userId);
        if (!(requester instanceof pennypal.model.Admin)) {
            sendJson(ex, 403, "{\"error\":\"Admin access required.\"}");
            return false;
        }
        return true;
    }

    private void saveAreasSafe() {
        try {
            java.io.PrintWriter pw = new java.io.PrintWriter(
                    new java.io.FileWriter("data/living_cost.txt", java.nio.charset.StandardCharsets.UTF_8));
            pennypal.model.LivingCostProfile[] rows = currencyConverter.getLivingCostsArray();
            for (int i = 0; i < currencyConverter.getLivingCostCount(); i++) {
                pennypal.model.LivingCostProfile r = rows[i];
                pw.println(r.getUniversity() + "|" + r.getCity() + "|" + r.getArea() + "|"
                        + r.getCategory() + "|" + r.getEstimatedAmountInCents() + "|" + r.getCurrency()
                        + "|" + r.getSource() + "|" + r.getLastUpdated() + "|" + r.getDataType());
            }
            pw.close();
        } catch (IOException e) {
            System.out.println("Warning: saving living_cost.txt failed: " + e.getMessage());
        }
    }

    private void saveRatesSafe() {
        try {
            java.io.PrintWriter pw = new java.io.PrintWriter(
                    new java.io.FileWriter("data/exchange_rates.txt", java.nio.charset.StandardCharsets.UTF_8));
            String[] pairs = currencyConverter.getRatePairs();
            // rewrite from raw arrays via converter getters
            String[][] raw = currencyConverter.getRatesRaw();
            for (int i = 0; i < raw.length; i++) {
                pw.println(raw[i][0] + "|" + raw[i][1] + "|" + raw[i][2] + "|"
                        + raw[i][3] + "|" + raw[i][4] + "|" + raw[i][5]);
            }
            pw.close();
        } catch (IOException e) {
            System.out.println("Warning: saving exchange_rates.txt failed: " + e.getMessage());
        }
    }

    /** System statistics and reference data for the admin overview page. */
    private String buildAdminOverviewJson() {
        StringBuilder sb = new StringBuilder();
        int studentCount = 0;
        int adminCount = 0;
        User[] all = userManager.getUsersArray();
        for (int i = 0; i < userManager.getUserCount(); i++) {
            if (all[i] instanceof pennypal.model.Student) {
                studentCount++;
            } else {
                adminCount++;
            }
        }
        long totalExpenseCents = 0;
        Expense[] allExpenses = expenseManager.getExpensesArray();
        for (int i = 0; i < expenseManager.getExpenseCount(); i++) {
            totalExpenseCents += allExpenses[i].getTotalCents();
        }
        long outstandingCents = 0;
        Settlement[] allSettlements = settlementManager.getSettlementsArray();
        int pendingCount = 0;
        int paidCount = 0;
        for (int i = 0; i < settlementManager.getSettlementCount(); i++) {
            Settlement s = allSettlements[i];
            if (s.getStatus().equals(Settlement.STATUS_PENDING)) {
                pendingCount++;
                outstandingCents += s.getAmountInCents();
            } else if (s.getStatus().equals(Settlement.STATUS_PAID)) {
                paidCount++;
            }
        }
        sb.append("{\"students\":").append(studentCount)
                .append(",\"admins\":").append(adminCount)
                .append(",\"groups\":").append(groupManager.getGroupCount())
                .append(",\"expenses\":").append(expenseManager.getExpenseCount())
                .append(",\"totalExpense\":\"").append(ExpenseManager.centsToString(totalExpenseCents))
                .append("\",\"settlements\":").append(settlementManager.getSettlementCount())
                .append(",\"pending\":").append(pendingCount)
                .append(",\"paid\":").append(paidCount)
                .append(",\"outstanding\":\"").append(ExpenseManager.centsToString(outstandingCents))
                .append("\",\"reminders\":").append(reminderManager.getReminderCount())
                .append(",\"trips\":").append(tripManager.getTripCount())
                .append(",\"users\":[");
        boolean first = true;
        for (int i = 0; i < userManager.getUserCount(); i++) {
            if (!first) {
                sb.append(",");
            }
            first = false;
            User u = all[i];
            sb.append("{\"id\":\"").append(u.getUserId())
                    .append("\",\"name\":\"").append(Json.escape(u.getFullName()))
                    .append("\",\"role\":\"").append(u.getRoleName()).append("\"}");
        }
        sb.append("],\"areas\":[");
        String[] areas = currencyConverter.getAllAreas();
        for (int i = 0; i < areas.length; i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append("\"").append(Json.escape(areas[i])).append("\"");
        }
        sb.append("],\"rates\":[");
        String[][] raw = currencyConverter.getRatesRaw();
        for (int i = 0; i < raw.length; i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append("{\"pair\":\"").append(Json.escape(raw[i][0] + " -> " + raw[i][1]))
                    .append("\",\"rate\":\"").append(raw[i][2])
                    .append("\",\"updated\":\"").append(Json.escape(raw[i][4])).append("\"}");
        }
        sb.append("]}");
        return sb.toString();
    }

    /** Display name: username when available, otherwise full name. */
    private String nameOf(String userId) {
        User u = userManager.findUserById(userId);
        if (u == null) {
            return userId;
        }
        if (u instanceof pennypal.model.Student) {
            String uname = ((pennypal.model.Student) u).getUsername();
            if (uname != null && !uname.isEmpty()) {
                return uname;
            }
        }
        return u.getFullName();
    }

    // ------------------------------------------------------------------
    // static files + IO helpers
    // ------------------------------------------------------------------

    private void serveStatic(HttpExchange ex, String path) throws IOException {
        // prevent path traversal
        Path file = Path.of("web", path.replaceFirst("/", "").replace("..", ""));
        if (!Files.exists(file)) {
            sendBytes(ex, 404, "Not found".getBytes(StandardCharsets.UTF_8), "text/plain");
            return;
        }
        String name = file.getFileName().toString();
        String type = "text/html; charset=utf-8";
        if (name.endsWith(".css")) {
            type = "text/css; charset=utf-8";
        } else if (name.endsWith(".js")) {
            type = "application/javascript; charset=utf-8";
        }
        sendBytes(ex, 200, Files.readAllBytes(file), type);
    }

    private String readBody(HttpExchange ex) throws IOException {
        InputStream in = ex.getRequestBody();
        StringBuilder sb = new StringBuilder();
        byte[] buf = new byte[1024];
        int n;
        while ((n = in.read(buf)) > 0) {
            sb.append(new String(buf, 0, n, StandardCharsets.UTF_8));
        }
        return sb.toString();
    }

    private void sendJson(HttpExchange ex, int status, String json) throws IOException {
        sendBytes(ex, status, json.getBytes(StandardCharsets.UTF_8), "application/json");
    }

    private void sendBytes(HttpExchange ex, int status, byte[] data, String type) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(status, data.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(data);
        }
    }
}
