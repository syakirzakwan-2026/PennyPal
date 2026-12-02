# 03 --- Architecture and Class Contracts

## 1. Recommended architecture

Use three logical layers:

1.  **GUI layer:** screens, forms, tables, buttons and navigation.
2.  **Service/domain layer:** Java objects, validation, calculations and
    business rules.
3.  **Data/integration layer:** text-file persistence and AI HTTP
    requests.

The GUI calls Java service methods. The GUI must not calculate expense
splits or write directly to data files.

## 2. Suggested package structure

Use one root package, for example `splitmate`.

``` text
src/
└── splitmate/
    ├── Main.java
    ├── model/
    │   ├── User.java
    │   ├── Student.java
    │   ├── Admin.java
    │   ├── ExpenseGroup.java
    │   ├── Expense.java
    │   ├── Settlement.java
    │   ├── Reminder.java
    │   └── LivingCostProfile.java
    ├── service/
    │   ├── GroupManager.java
    │   ├── ExpenseManager.java
    │   ├── SettlementManager.java
    │   ├── ReminderManager.java
    │   └── CurrencyConverter.java
    ├── data/
    │   └── FileManager.java
    ├── ai/
    │   ├── AIHelper.java
    │   └── AIServiceException.java
    ├── exception/
    │   ├── DuplicateUserException.java
    │   ├── InvalidExpenseException.java
    │   ├── InvalidSettlementException.java
    │   └── GroupNotFoundException.java
    └── ui/
        ├── LoginView.java
        ├── RegisterView.java
        ├── DashboardView.java
        ├── GroupView.java
        ├── ExpenseView.java
        ├── SettlementView.java
        └── AIInsightsView.java
```

If the team uses JavaFX, the `ui` classes may be JavaFX
controllers/views. Keep the backend classes independent of JavaFX so
they can be tested separately.

## 3. Array-only storage rule

Every manager that stores objects in memory must use a plain array and a
separate counter.

Example:

``` java
private Student[] students = new Student[200];
private int studentCount = 0;

private ExpenseGroup[] groups = new ExpenseGroup[100];
private int groupCount = 0;

private Expense[] expenses = new Expense[1000];
private int expenseCount = 0;

private Settlement[] settlements = new Settlement[2000];
private int settlementCount = 0;
```

Adding an object:

``` java
if (expenseCount >= expenses.length) {
    throw new IllegalStateException("Expense storage is full.");
}

expenses[expenseCount] = newExpense;
expenseCount++;
```

Searching:

``` java
public Expense findExpenseById(String id) {
    for (int i = 0; i < expenseCount; i++) {
        if (expenses[i].getId().equals(id)) {
            return expenses[i];
        }
    }
    return null;
}
```

Do not use Java Collections Framework types to store project objects.
Avoid `Arrays.asList`, `List`, `Map`, `Set`, `ArrayList`, `LinkedList`,
`HashMap`, `HashSet`, `Vector`, `Stack`, `Queue` and collection-based
streams.

A `Scanner` for keyboard input is not a collection. Basic arrays such as
`String[]` are allowed.

## 4. Class responsibilities and suggested fields

These are starter contracts, not mandatory exact signatures. Agree on
names and signatures before parallel coding.

### `User` --- abstract parent

Suggested fields: - `String userId` - `String fullName` - `String email`

Suggested methods: - `public abstract String getRoleName()` -
`public abstract void displayMenu()` (if a console menu is required) -
Getters and setters as needed

### `Student extends User`

Suggested fields: - `String university` - `String city` -
`String residentialArea` - `String homeCurrency` -
`String preferredLanguage`

Override: - `getRoleName()` returns `"Student"`. - `displayMenu()`
displays student actions if the course requires a text menu.

### `Admin extends User` (optional)

Suggested field: - `String adminLevel`

Override: - `getRoleName()` returns `"Admin"`. - `displayMenu()`
displays admin actions if implemented.

### `ExpenseGroup`

Suggested fields: - `String groupId` - `String groupName` -
`String createdByUserId` - `String createdDate`

Membership can be stored in a separate membership array/file using group
ID and user ID. This avoids a collection inside the class.

### `Expense`

Suggested fields: - `String expenseId` - `String groupId` -
`String description` - `double amount` (prefer integer cents or
`BigDecimal` if permitted and taught; do not use floating-point equality
for money) - `String currency` - `String payerUserId` -
`String expenseDate`

The participants and their shares can be stored as separate
`ExpenseShare` records in an array/file. This is clearer than embedding
a dynamic collection.

### `ExpenseShare` (recommended additional class)

Suggested fields: - `String expenseId` - `String participantUserId` -
`long shareInCents`

### `Settlement`

Suggested fields: - `String settlementId` - `String expenseId` -
`String debtorUserId` - `String creditorUserId` - `long amountInCents` -
`String dueDate` - `String status` (`PENDING`, `PAID`, `DISPUTED`,
`CANCELLED`) - `String paidDate`

### `Reminder`

Suggested fields: - `String reminderId` - `String settlementId` -
`String recipientUserId` - `String message` - `String reminderDate` -
`String status` (`UNREAD`, `READ`)

### `LivingCostProfile`

Suggested fields: - `String university` - `String city` -
`String area` - `String category` - `long estimatedAmountInCents` -
`String currency` - `String source` - `String lastUpdated`

### `GroupManager`

Responsibilities: - Create group. - Add/remove member (if removal is
allowed). - Find group. - Check membership. - List groups for a user.

### `ExpenseManager`

Responsibilities: - Validate and create expense. - Validate payer and
participants. - Calculate equal/custom shares. - Ensure shares sum to
the expense total. - Create `ExpenseShare` records. - Request settlement
obligations from `SettlementManager` or return share results to it.

### `SettlementManager`

Responsibilities: - Create obligations from expense shares. - Calculate
outstanding amount. - Record a payment. - Validate that payment does not
exceed the outstanding balance. - Calculate eligible on-time settlement
percentage.

### `ReminderManager`

Responsibilities: - Check due dates. - Create reminders for
approaching/overdue settlements. - Avoid duplicate reminders. - Mark
reminder read.

### `CurrencyConverter`

Responsibilities: - Find stored rate by currency pair. - Convert an
amount using the stored rate. - Return rate metadata (source and
last-updated date). - Never claim a stored rate is live.

### `FileManager`

Responsibilities: - Load all data files into arrays and update
counters. - Save arrays/counters to text files. - Create missing data
files. - Handle malformed lines safely (report/skip or stop with a clear
error; agree on one policy). - Save after successful operations.

### `AIHelper`

Required method: -
`public String ask(String prompt) throws AIServiceException`

Responsibilities: - Read API key from local config. - Make HTTP request
with `HttpURLConnection`. - Read response text. - Extract generated text
using the approach allowed by the assignment. - Throw
`AIServiceException` on missing key, network failure, non-success
response or invalid response. - Append every displayed AI response to
`ai_log.txt`.

## 5. Inheritance and polymorphism demonstration

Required hierarchy:

``` text
             User (abstract)
              /          \
         Student         Admin
```

The same `User` reference can point to either subclass:

``` java
User currentUser = student;
System.out.println(currentUser.getRoleName());
```

The overridden method executes according to the actual object type.
Demonstrate this in your code explanation and video.

## 6. Service method contracts --- agree before coding

Suggested shared method signatures:

``` java
// GroupManager
public boolean createGroup(String groupName, String creatorUserId);
public boolean addMember(String groupId, String userId);
public boolean isMember(String groupId, String userId);
public ExpenseGroup findGroupById(String groupId);

// ExpenseManager
public Expense createEqualSplitExpense(
    String groupId,
    String description,
    long totalCents,
    String payerUserId,
    String[] participantUserIds,
    String expenseDate
) throws InvalidExpenseException;

// SettlementManager
public long getOutstandingCents(String debtorUserId, String creditorUserId);
public void recordPayment(String settlementId, long amountCents, String paidDate)
    throws InvalidSettlementException;

// ReminderManager
public void generateDueReminders(String todayDate);

// CurrencyConverter
public long convertCents(long amountCents, String fromCurrency, String toCurrency);

// AIHelper
public String ask(String prompt) throws AIServiceException;
```

Before implementation, members must agree whether each method returns an
object, boolean, ID or throws an exception. Do not independently invent
different method signatures in separate branches.

## 7. Money and rounding

Prefer storing money as integer cents (for example, RM12.35 = 1235
cents). This avoids common floating-point rounding errors.

For equal splitting: 1. `baseShare = totalCents / participantCount` 2.
`remainder = totalCents % participantCount` 3. Give one extra cent to
the first `remainder` participants in a stable participant order. 4.
Verify the sum of all shares equals `totalCents`.

If your team uses `BigDecimal`, confirm that it is permitted and
understood. Do not compare `double` values using `==`.
