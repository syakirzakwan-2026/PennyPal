package pennypal.service;

import pennypal.model.User;

/**
 * Trip Mode: separate expense groups for holidays/outings with a budget,
 * member contributions and trip expense history.
 * Plain arrays and counters only (no Java Collections).
 */
public class TripManager {

    private String[] tripIds = new String[100];
    private String[] tripNames = new String[100];
    private String[] tripCreators = new String[100];
    private long[] tripBudgetsCents = new long[100];
    private int tripCount = 0;

    // trip members + contributions (parallel arrays)
    private String[] memberTripIds = new String[500];
    private String[] memberUserIds = new String[500];
    private long[] memberContributionsCents = new long[500];
    private int tripMemberCount = 0;

    // trip expenses (parallel arrays)
    private String[] expenseTripIds = new String[1000];
    private String[] expenseDescriptions = new String[1000];
    private long[] expenseAmountsCents = new long[1000];
    private String[] expensePayerIds = new String[1000];
    private String[] expenseDates = new String[1000];
    private int tripExpenseCount = 0;

    private int nextTripNumber = 1;
    private UserManager userManager;

    public TripManager(UserManager userManager) {
        this.userManager = userManager;
    }

    public int getNextTripNumber() {
        return nextTripNumber;
    }

    public void setNextTripNumber(int n) {
        this.nextTripNumber = n;
    }

    public String getTripId(int i) {
        return tripIds[i];
    }

    public String getTripName(int i) {
        return tripNames[i];
    }

    public String getTripCreator(int i) {
        return tripCreators[i];
    }

    public long getTripBudgetCents(int i) {
        return tripBudgetsCents[i];
    }

    public int getTripCount() {
        return tripCount;
    }

    public int getTripMemberCount() {
        return tripMemberCount;
    }

    public String getMemberTripId(int i) {
        return memberTripIds[i];
    }

    public String getMemberUserId(int i) {
        return memberUserIds[i];
    }

    public long getMemberContributionCents(int i) {
        return memberContributionsCents[i];
    }

    public int getTripExpenseCount() {
        return tripExpenseCount;
    }

    public String getExpenseTripId(int i) {
        return expenseTripIds[i];
    }

    public String getExpenseDescription(int i) {
        return expenseDescriptions[i];
    }

    public long getExpenseAmountCents(int i) {
        return expenseAmountsCents[i];
    }

    public String getExpensePayerId(int i) {
        return expensePayerIds[i];
    }

    public String getExpenseDate(int i) {
        return expenseDates[i];
    }

    public String generateTripId() {
        String id = String.format("T%03d", nextTripNumber);
        nextTripNumber++;
        return id;
    }

    // ----- loaders (FileManager) -----

    public void addTripDirect(String id, String name, String creatorId, long budgetCents) {
        if (tripCount >= tripIds.length) {
            throw new IllegalStateException("Trip storage is full.");
        }
        tripIds[tripCount] = id;
        tripNames[tripCount] = name;
        tripCreators[tripCount] = creatorId;
        tripBudgetsCents[tripCount] = budgetCents;
        tripCount++;
        try {
            int num = Integer.parseInt(id.substring(1));
            if (num >= nextTripNumber) {
                nextTripNumber = num + 1;
            }
        } catch (Exception ignored) {
        }
    }

    public void addTripMemberDirect(String tripId, String userId, long contributionCents) {
        if (tripMemberCount >= memberTripIds.length) {
            throw new IllegalStateException("Trip member storage is full.");
        }
        memberTripIds[tripMemberCount] = tripId;
        memberUserIds[tripMemberCount] = userId;
        memberContributionsCents[tripMemberCount] = contributionCents;
        tripMemberCount++;
    }

    public void addTripExpenseDirect(String tripId, String description,
                                     long amountCents, String payerId, String date) {
        if (tripExpenseCount >= expenseTripIds.length) {
            throw new IllegalStateException("Trip expense storage is full.");
        }
        expenseTripIds[tripExpenseCount] = tripId;
        expenseDescriptions[tripExpenseCount] = description;
        expenseAmountsCents[tripExpenseCount] = amountCents;
        expensePayerIds[tripExpenseCount] = payerId;
        expenseDates[tripExpenseCount] = date;
        tripExpenseCount++;
    }

    // ----- actions -----

    public boolean createTrip(String name, String creatorId, long budgetCents) {
        if (name == null || name.trim().isEmpty() || name.contains("|")) {
            return false;
        }
        if (budgetCents <= 0) {
            return false;
        }
        if (userManager.findUserById(creatorId) == null) {
            return false;
        }
        String id = generateTripId();
        addTripDirect(id, name.trim(), creatorId, budgetCents);
        addTripMemberDirect(id, creatorId, 0); // creator joins automatically
        return true;
    }

    public int findTripIndex(String tripId) {
        for (int i = 0; i < tripCount; i++) {
            if (tripIds[i].equals(tripId)) {
                return i;
            }
        }
        return -1;
    }

    public boolean isTripMember(String tripId, String userId) {
        for (int i = 0; i < tripMemberCount; i++) {
            if (memberTripIds[i].equals(tripId) && memberUserIds[i].equals(userId)) {
                return true;
            }
        }
        return false;
    }

    public boolean addTripMember(String tripId, String userId) {
        if (findTripIndex(tripId) < 0) {
            return false;
        }
        if (userManager.findUserById(userId) == null) {
            return false;
        }
        if (isTripMember(tripId, userId)) {
            return false;
        }
        addTripMemberDirect(tripId, userId, 0);
        return true;
    }

    /** Adds (or increases) a member's contribution to the trip fund. */
    public boolean addContribution(String tripId, String userId, long amountCents) {
        if (amountCents <= 0 || findTripIndex(tripId) < 0) {
            return false;
        }
        if (!isTripMember(tripId, userId)) {
            return false;
        }
        for (int i = 0; i < tripMemberCount; i++) {
            if (memberTripIds[i].equals(tripId) && memberUserIds[i].equals(userId)) {
                memberContributionsCents[i] += amountCents;
                return true;
            }
        }
        return false;
    }

    /** Records a trip expense. Must not push total spending over the budget. */
    public boolean addTripExpense(String tripId, String description,
                                  long amountCents, String payerId, String date) {
        int idx = findTripIndex(tripId);
        if (idx < 0 || amountCents <= 0) {
            return false;
        }
        if (description == null || description.trim().isEmpty() || description.contains("|")) {
            return false;
        }
        if (!isTripMember(tripId, payerId)) {
            return false;
        }
        long total = totalSpentCents(tripId);
        if (total + amountCents > tripBudgetsCents[idx]) {
            return false; // would exceed the trip budget
        }
        addTripExpenseDirect(tripId, description.trim(), amountCents, payerId, date);
        return true;
    }

    public long totalSpentCents(String tripId) {
        long total = 0;
        for (int i = 0; i < tripExpenseCount; i++) {
            if (expenseTripIds[i].equals(tripId)) {
                total += expenseAmountsCents[i];
            }
        }
        return total;
    }

    public long totalContributedCents(String tripId) {
        long total = 0;
        for (int i = 0; i < tripMemberCount; i++) {
            if (memberTripIds[i].equals(tripId)) {
                total += memberContributionsCents[i];
            }
        }
        return total;
    }

    /** Registered students not yet in this trip (for the add-member dropdown). */
    public User[] getCandidateMembers(String tripId) {
        User[] all = userManager.getUsersArray();
        int total = userManager.getUserCount();
        int matches = 0;
        for (int i = 0; i < total; i++) {
            if (!isTripMember(tripId, all[i].getUserId())) {
                matches++;
            }
        }
        User[] result = new User[matches];
        int index = 0;
        for (int i = 0; i < total; i++) {
            if (!isTripMember(tripId, all[i].getUserId())) {
                result[index] = all[i];
                index++;
            }
        }
        return result;
    }

    /** Trip indexes the user belongs to (result array of indexes). */
    public int[] getTripIndexesForUser(String userId) {
        int matches = 0;
        for (int i = 0; i < tripMemberCount; i++) {
            if (memberUserIds[i].equals(userId) && findTripIndex(memberTripIds[i]) >= 0) {
                matches++;
            }
        }
        int[] result = new int[matches];
        int index = 0;
        for (int i = 0; i < tripMemberCount; i++) {
            if (memberUserIds[i].equals(userId) && findTripIndex(memberTripIds[i]) >= 0) {
                result[index] = findTripIndex(memberTripIds[i]);
                index++;
            }
        }
        return result;
    }

    /** Contribution of one user in one trip. */
    public long getContribution(String tripId, String userId) {
        for (int i = 0; i < tripMemberCount; i++) {
            if (memberTripIds[i].equals(tripId) && memberUserIds[i].equals(userId)) {
                return memberContributionsCents[i];
            }
        }
        return 0;
    }
}
