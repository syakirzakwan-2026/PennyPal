# 04 --- Text Files and Persistence

## 1. General rules

-   Use `.txt` files for application data.
-   Load records into plain Java arrays at startup.
-   Maintain a separate integer counter for each array.
-   Save updated data after successful create/update operations.
-   On restart, reload records so the application restores its previous
    state.
-   Use stable unique IDs to connect related records.
-   Use UTF-8 when reading/writing multilingual text.
-   Choose one delimiter and escape it safely. The examples below use
    `|`; reject or escape `|` in user-entered fields.
-   Never store the real API key in a tracked file.

## 2. Suggested files and formats

All formats below are proposals. The whole team must agree before
implementing them.

### `users.txt`

Format:

``` text
userId|role|fullName|email|passwordHash|university|city|area|homeCurrency|language
```

Example (demo only):

``` text
U001|STUDENT|Demo Student|demo@example.test|DEMO_HASH|Example University|Kuala Lumpur|Bangsar|BDT|EN
```

For a classroom prototype, discuss authentication expectations with your
lecturer. Do not use real student passwords in sample files. Do not
store plaintext passwords in a repository. A real deployment would
require proper password hashing and secure credential handling.

### `groups.txt`

Format:

``` text
groupId|groupName|createdByUserId|createdDate
```

Example:

``` text
G001|Apartment A|U001|2026-12-01
```

### `memberships.txt`

Format:

``` text
groupId|userId|joinedDate|membershipStatus
```

Example:

``` text
G001|U001|2026-12-01|ACTIVE
```

### `expenses.txt`

Format:

``` text
expenseId|groupId|description|totalCents|currency|payerUserId|expenseDate
```

Example:

``` text
E001|G001|Groceries|20000|MYR|U001|2026-12-02
```

`20000` cents means RM200.00.

### `expense_shares.txt`

Format:

``` text
expenseId|participantUserId|shareCents
```

Example:

``` text
E001|U001|5000
E001|U002|5000
E001|U003|5000
E001|U004|5000
```

### `settlements.txt`

Format:

``` text
settlementId|expenseId|debtorUserId|creditorUserId|amountCents|dueDate|status|paidDate
```

Example:

``` text
ST001|E001|U002|U001|5000|2026-12-05|PENDING|
```

### `reminders.txt`

Format:

``` text
reminderId|settlementId|recipientUserId|message|reminderDate|status
```

Example:

``` text
R001|ST001|U002|Settlement due soon|2026-12-04|UNREAD
```

### `living_cost.txt`

Format:

``` text
university|city|area|category|amountCents|currency|source|lastUpdated|dataType
```

Example:

``` text
Example University|Kuala Lumpur|Bangsar|FOOD|65000|MYR|Team sample dataset|2026-12-01|SAMPLE
```

The amount is RM650.00. `dataType` must distinguish `SAMPLE` from
`RESEARCHED_REFERENCE`.

### `exchange_rates.txt`

Format:

``` text
baseCurrency|targetCurrency|rate|source|lastUpdated|dataType
```

Example:

``` text
MYR|BDT|28.00|Team sample rate|2026-12-01|SAMPLE
```

This example is not a current exchange rate. The application must show
the rate date and a message that stored rates are reference-only, not
live.

### `ai_log.txt`

Format:

``` text
timestamp|userId|feature|promptSummary|response
```

Do not log API keys, passwords or unnecessary personal information.
Escape delimiters and newlines before writing records.

## 3. Local configuration

Create `config.example.txt` and commit that file:

``` text
AI_API_KEY=PASTE_YOUR_OWN_KEY_LOCALLY
AI_API_URL=PROVIDER_DOCUMENTED_ENDPOINT
AI_MODEL=PROVIDER_MODEL_NAME
```

Each developer creates their own local `config.txt`. Add `config.txt` to
`.gitignore`.

Do not invent the endpoint or request JSON. Follow the selected AI
provider's current API documentation and your assignment's requirements.
Keep the provider, endpoint and model consistent across the team.

## 4. FileManager responsibilities

Suggested methods:

``` java
public void loadUsers();
public void saveUsers();

public void loadGroups();
public void saveGroups();

public void loadMemberships();
public void saveMemberships();

public void loadExpenses();
public void saveExpenses();

public void loadExpenseShares();
public void saveExpenseShares();

public void loadSettlements();
public void saveSettlements();

public void loadReminders();
public void saveReminders();
```

You may use one `FileManager` class with separate methods, or small
helper methods. Do not use Java Collections to hold records.

## 5. Persistence lifecycle

At application startup: 1. Create a `FileManager`. 2. Ensure required
files exist. 3. Load each file into its corresponding array. 4. Set each
counter to the number of valid records loaded. 5. Validate relationships
where practical (for example, an expense's group ID exists). 6. Open the
login screen.

After a successful change: 1. Validate the operation. 2. Update the
in-memory array and counter. 3. Save the relevant file. 4. Show success
only after the save succeeds.

At shutdown, optionally save all data again. Do not rely only on
shutdown saving; save after successful operations so an unexpected exit
does not lose all changes.

## 6. File safety and error cases

Test: - File does not exist. - File exists but is empty. - One malformed
line. - Duplicate ID. - File cannot be written. - Text contains
delimiter characters. - Application restarts after adding records.

Choose a consistent malformed-line policy. For a student project, you
may skip malformed lines while printing/logging a clear warning, but do
not silently treat corrupted data as valid.
