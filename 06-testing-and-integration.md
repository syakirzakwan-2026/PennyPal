# 06 --- Integration and Test Plan

## 1. Integration rules

-   Integrate continuously, not at the end.
-   Merge one working module at a time.
-   After each merge, compile the entire project.
-   Do not change a shared method signature without telling the other
    members.
-   If a class or field name changes, update all dependent modules in
    the same pull request.
-   Keep a small demo dataset so everyone tests with the same IDs and
    expected results.

## 2. Integration order

1.  Models and class contracts.
2.  FileManager and arrays/counters.
3.  Registration/login.
4.  Groups and memberships.
5.  Expense creation and splitting.
6.  Settlement creation and payment.
7.  Reminders and reliability history.
8.  Reference cost and currency tools.
9.  AI integration.
10. GUI polish and full user journey.

## 3. Core test cases

### Accounts

  --------------------------------------------------------------------------
  Test                    Input/action            Expected result
  ----------------------- ----------------------- --------------------------
  A01                     Register valid student  Account saved

  A02                     Register duplicate      `DuplicateUserException`
                          email                   caught; clear message

  A03                     Login with valid        Student dashboard opens
                          credentials             

  A04                     Login with invalid      Login rejected without
                          credentials             crash

  A05                     Restart application     Student can still log in
  --------------------------------------------------------------------------

### Groups

  Test   Input/action                   Expected result
  ------ ------------------------------ -------------------------------
  G01    Create group with valid name   Group saved
  G02    Add registered student         Membership saved
  G03    Add same student twice         Duplicate membership rejected
  G04    Add unknown user ID            Clear validation error
  G05    Open group as non-member       Access denied

### Expenses and splits

  ---------------------------------------------------------------------------
  Test                    Input/action            Expected result
  ----------------------- ----------------------- ---------------------------
  E01                     RM200 split between 4   RM50 each
                          participants            

  E02                     RM100 split between 3   Shares total exactly
                          participants            RM100.00

  E03                     Zero or negative amount `InvalidExpenseException`
                                                  caught

  E04                     Payer is not group      Expense rejected
                          member                  

  E05                     Participant is not      Expense rejected
                          group member            

  E06                     Restart after expense   Expense and shares reload
  ---------------------------------------------------------------------------

### Settlements

  ------------------------------------------------------------------------------
  Test                    Input/action            Expected result
  ----------------------- ----------------------- ------------------------------
  S01                     Create obligation       Correct debtor, creditor and
                                                  amount

  S02                     Record valid payment    Outstanding amount decreases

  S03                     Pay more than           `InvalidSettlementException`
                          outstanding             caught

  S04                     Mark fully paid         Status and paid date saved

  S05                     Restart application     Settlement status reloads

  S06                     Pending item before due Not counted as overdue
                          date                    

  S07                     Pending item after due  Overdue status/reminder
                          date                    appears
  ------------------------------------------------------------------------------

### Reminders and reliability

  -----------------------------------------------------------------------
  Test                    Input/action            Expected result
  ----------------------- ----------------------- -----------------------
  R01                     Settlement due soon     Reminder generated

  R02                     Same check run again    No duplicate reminder

  R03                     Settlement paid         Included as on-time
                          on/before due date      

  R04                     Settlement paid after   Included as late
                          due date                

  R05                     Pending settlement      Excluded from
                                                  reliability percentage

  R06                     No eligible settled     Display "Not enough
                          records                 history" rather than
                                                  divide by zero
  -----------------------------------------------------------------------

### Reference tools

  -----------------------------------------------------------------------
  Test                    Input/action            Expected result
  ----------------------- ----------------------- -----------------------
  C01                     Select area with stored Estimate displayed with
                          data                    source/date

  C02                     Select unknown area     "No reference data
                                                  available"

  C03                     Convert with stored     Correct arithmetic
                          rate                    result

  C04                     Select unsupported      Clear error
                          currency pair           

  C05                     Open app offline        Stored estimates/rates
                                                  still work
  -----------------------------------------------------------------------

### AI

  -----------------------------------------------------------------------
  Test                    Input/action            Expected result
  ----------------------- ----------------------- -----------------------
  AI01                    Valid key and internet  AI response displayed

  AI02                    Missing key             `AIServiceException`
                                                  caught; fallback shown

  AI03                    No internet             `AIServiceException`
                                                  caught; app remains
                                                  usable

  AI04                    Provider returns error  Clear fallback shown

  AI05                    AI response displayed   Response appended to
                                                  `ai_log.txt`

  AI06                    Inspect prompt          No password, API key or
                                                  exact home address
                                                  included
  -----------------------------------------------------------------------

## 4. Full end-to-end demonstration test

Use a clean demo dataset:

-   Student A, Student B, Student C and Student D.
-   One group named `Apartment Demo`.
-   Student A records RM200 groceries for all four members.
-   Split equal: RM50 per student.
-   Student B, C and D each owe Student A RM50.
-   Student B pays RM50.
-   Student C remains pending.
-   Student D has a due date in the past for the reminder demonstration.
-   View balances and reminders.
-   Request AI analysis of the group's expense summary.
-   Close and reopen the application.
-   Confirm groups, expenses, shares, settlements and reminders remain.

Do not use real classmates' personal or financial information in the
demo.

## 5. Pre-merge checklist

-   [ ] Project compiles.
-   [ ] No prohibited Collections used to store objects.
-   [ ] No API key or private data committed.
-   [ ] New/changed methods documented.
-   [ ] Relevant test cases run.
-   [ ] File format changes communicated.
-   [ ] Existing end-to-end flow still works.
-   [ ] Pull request explains what changed and how it was tested.

## 6. Search for prohibited APIs

Before submission, search the codebase for: - `ArrayList` -
`LinkedList` - `HashMap` - `HashSet` - `Vector` - `Queue` - `List<` -
`Map<` - `Set<` - `Collections`

Review each match manually. The restriction is about storing project
objects in Java Collections Framework types. Do not accidentally remove
permitted utility classes such as `Scanner` if your course assignment
requires them.
