# 01 --- Project Specification

## 1. Project overview

SplitMate is a Java-based group expense and cost-of-living management
application for international university students, especially students
sharing off-campus accommodation. It helps roommates record common
expenses, calculate individual shares, monitor settlements and
reminders, and understand their spending. Optional supporting tools
include stored cost-of-living estimates, stored-rate currency conversion
and multilingual interface labels. A Generative AI assistant analyses
financial summaries and provides explanations and budgeting suggestions.

## 2. Objectives

1.  Simplify the recording and splitting of shared expenses.
2.  Improve visibility of outstanding balances and settlement history.
3.  Help students compare their spending with stored local reference
    estimates.
4.  Support students who use different home currencies and interface
    languages.
5.  Generate useful AI explanations from actual application records.

## 3. Target users and roles

### Student

A registered student can: - Sign up and log in. - Maintain a profile:
display name, university, city/area, home currency and preferred
language. - Create a group and invite/add registered students using
their application IDs. - View groups they belong to. - Add shared
expenses to a group. - Select the payer and participants. - Choose equal
split; custom split can be added after equal split works. - View expense
history and balances. - View settlement requests and record/confirm
payment status. - View in-app reminders. - View area cost estimates and
use the currency converter. - Request AI financial insights.

### Admin (optional, only if time permits)

An admin can: - Add/edit supported university and area reference
records. - Maintain cost-of-living reference figures. - Maintain
reference exchange rates and their update dates. - View basic system
records.

**MVP recommendation:** If admin features threaten completion, let the
team maintain reference text files manually and focus on student
functionality.

## 4. Functional modules

  ---------------------------------------------------------------------------------
  ID               Module                                    MVP? Description
  ---------------- ------------------------ --------------------- -----------------
  F01              Student account/profile                    Yes Register, log in
                                                                  and maintain
                                                                  student profile

  F02              Group management                           Yes Create groups and
                                                                  add registered
                                                                  members

  F03              Shared expenses                            Yes Record expense,
                                                                  payer, date,
                                                                  description and
                                                                  participants

  F04              Expense splitting                          Yes Calculate equal
                                                                  shares; custom
                                                                  shares are an
                                                                  extension

  F05              Settlement tracking                        Yes Create, view and
                                                                  update
                                                                  outstanding
                                                                  settlement
                                                                  records

  F06              Persistence                                Yes Save and reload
                                                                  all application
                                                                  records

  F07              GUI                                        Yes Screens connected
                                                                  to Java backend

  F08              Inheritance/exceptions                     Yes Demonstrate
                                                                  required OOP and
                                                                  error handling

  F09              GenAI insights                             Yes Generate AI
                                                                  analysis through
                                                                  the required
                                                                  AIHelper

  F10              Reminders                            Extension In-app reminders
                                                                  for
                                                                  pending/overdue
                                                                  settlements

  F11              Reliability history                  Extension On-time
                                                                  settlement
                                                                  percentage from
                                                                  eligible records

  F12              Cost-of-living reference             Extension Stored estimates
                                                                  by city/area

  F13              Currency conversion                  Extension Convert using
                                                                  locally stored
                                                                  reference rates

  F14              Multilingual labels                  Extension Predefined
                                                                  translations for
                                                                  selected UI
                                                                  labels
  ---------------------------------------------------------------------------------

## 5. Main screens

1.  **Welcome/Login:** login form and link to registration.
2.  **Registration:** name, email, password, university, city/area, home
    currency and language.
3.  **Dashboard:** groups, current balances, pending settlements and
    reminders.
4.  **Groups:** create group, view members and open a group.
5.  **Group details:** expense list, add expense and member balances.
6.  **Add expense:** description, amount, payer, date, participants and
    split method.
7.  **Settlements:** amount owed, creditor, due date and status;
    record/confirm settlement.
8.  **Insights:** request AI summary and display generated response.
9.  **Tools (extension):** cost-of-living estimate, currency conversion
    and language settings.

## 6. Core business rules

### Accounts and groups

-   Every user has a unique user ID and email.
-   Only registered users can be added to groups.
-   A user can only view groups of which they are a member.
-   A group must have at least two members before shared expenses can be
    recorded.
-   Group IDs and record IDs must be unique.

### Expenses and splitting

-   Expense amount must be greater than zero.
-   The payer must be a member of the selected group.
-   Every selected participant must be a member of the selected group.
-   A participant must not appear more than once in one expense.
-   Equal split is calculated among selected participants only.
-   Use two decimal places for currency.
-   The sum of allocated shares must equal the original expense amount
    exactly to two decimal places.
-   The payer's own share is not owed to another person.
-   For each non-payer participant, create an amount owed to the payer.
-   Use a consistent rounding rule. For equal splits, calculate in cents
    and distribute any remaining cents deterministically (for example,
    to the first participants in a stable order). Do not lose or create
    cents.

### Settlements

-   A settlement must refer to a valid expense and valid debtor/creditor
    users.
-   Settlement amount must be greater than zero and cannot exceed the
    outstanding amount.
-   A settlement can only be marked paid by an authorised group
    participant according to the team's chosen rule.
-   Do not silently delete a confirmed settlement. Use a
    correction/dispute workflow if implemented.
-   Pending settlements do not count as late payments until their due
    date has passed.
-   Disputed or cancelled records are excluded from the reliability
    calculation.

### Reminders and reliability

-   A reminder is generated when a pending settlement approaches or
    passes its due date.
-   Avoid creating duplicate reminders for the same settlement and
    reminder type.
-   Reliability percentage = eligible on-time settled records / all
    eligible settled records × 100.
-   Pending, disputed and cancelled records are excluded.
-   Show the number of records used in the calculation beside the
    percentage.

### Currency and cost estimates

-   Reference rates must be stored with base currency, target currency,
    rate, source and last-updated date.
-   Clearly state that stored rates are not live rates.
-   Cost-of-living figures must include area, category, estimated
    amount, currency, source and last-updated date.
-   Sample/demo figures must be labelled as such.
-   Do not claim the application predicts future market prices.

### AI

-   AI analyses a summary of application records; Java remains
    responsible for all financial calculations.
-   AI must not create, edit or confirm expenses or settlements.
-   Do not send passwords, API keys, exact residential addresses or
    unnecessary personal data to the AI service.
-   If AI is unavailable, display a clear fallback message and keep
    non-AI functions working.

## 7. Non-functional requirements

-   Validate all user input.
-   Show understandable error messages.
-   Keep methods focused and class responsibilities clear.
-   Use consistent naming and indentation.
-   Keep API keys out of source control.
-   Save data after successful changes and reload it at startup.
-   Provide a demo dataset for testing, without real private student
    data.
