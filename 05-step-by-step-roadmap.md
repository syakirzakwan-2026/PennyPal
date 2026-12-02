# 05 --- Step-by-Step Coding Roadmap

Follow these milestones in order. Each milestone has a **definition of
done**. Do not move forward until the current milestone compiles and its
tests pass.

## Milestone 0 --- Team agreement and project setup

**All members** - \[ \] Confirm Java version. - \[ \] Confirm GUI
framework (JavaFX recommended). - \[ \] Confirm root package name. - \[
\] Confirm project folder and GitHub repository. - \[ \] Confirm the
class contracts in `03-architecture-and-class-contracts.md`. - \[ \]
Confirm text-file formats in `04-data-files-and-persistence.md`. - \[ \]
Assign the four roles. - \[ \] Create `main` and feature branches. - \[
\] Add `.gitignore` before any local config file is created.

**Definition of done:** Every member can clone the repository and
open/build the starter project.

## Milestone 1 --- Build the shared skeleton

**Member 1 leads; all members review** - \[ \] Create package folders. -
\[ \] Add `Main`. - \[ \] Add abstract `User`. - \[ \] Add `Student` and
optional `Admin`. - \[ \] Add a minimal GUI window. - \[ \] Add
placeholder service classes with agreed method signatures. - \[ \] Add
placeholder exception classes. - \[ \] Confirm the project compiles.

**Definition of done:** The application opens a GUI and demonstrates
`User` polymorphism in a small test or console output.

## Milestone 2 --- Implement models and arrays

**Members 1--3 lead their models; Member 4 reviews storage design** - \[
\] Implement `ExpenseGroup`. - \[ \] Implement `Expense`. - \[ \]
Implement `ExpenseShare`. - \[ \] Implement `Settlement`. - \[ \]
Implement `Reminder`. - \[ \] Implement model constructors, getters and
setters. - \[ \] Add plain arrays and counters to the manager classes. -
\[ \] Add ID generation rules. - \[ \] Compile after each class is
added.

**Definition of done:** A small test can create model objects, place
them in arrays and find them by ID without using Collections.

## Milestone 3 --- Implement file persistence early

**Member 4 leads; all members integrate** - \[ \] Implement file
creation. - \[ \] Implement load/save for users. - \[ \] Implement
load/save for groups and memberships. - \[ \] Implement load/save for
expenses and shares. - \[ \] Implement load/save for settlements. - \[
\] Implement load/save for reminders. - \[ \] Create safe demo data. -
\[ \] Test close/reopen and confirm records remain.

**Definition of done:** At least one record from every implemented core
module survives an application restart.

## Milestone 4 --- Accounts and group management

**Member 1 + Member 2** - \[ \] Registration validation. - \[ \]
Duplicate email/ID exception. - \[ \] Login flow. - \[ \] Create
group. - \[ \] Add members. - \[ \] Prevent duplicate group
membership. - \[ \] Display groups for the logged-in student. - \[ \]
Save and reload all account/group data.

**Definition of done:** Two demo students can log in, create a group and
see the same group membership after restart.

## Milestone 5 --- Expense creation and splitting

**Member 2 leads; Member 3 integrates settlement obligations** - \[ \]
Create expense form. - \[ \] Select group, payer and participants. - \[
\] Validate group membership. - \[ \] Implement equal split in cents. -
\[ \] Handle remainder cents deterministically. - \[ \] Save expense and
expense-share records. - \[ \] Create settlement obligations for
participants other than the payer. - \[ \] Display expense history and
each participant's share.

**Definition of done:** A four-person expense splits correctly, all
shares add to the original amount, and obligations are saved.

## Milestone 6 --- Settlements and reminders

**Member 3 leads** - \[ \] Display who owes whom. - \[ \] Display
outstanding amount. - \[ \] Record full payment. - \[ \] If implementing
partial payments, ensure the remaining amount is correct. - \[ \] Reject
payment above outstanding amount. - \[ \] Check due dates. - \[ \]
Generate in-app reminders without duplicates. - \[ \] Calculate on-time
reliability history using eligible settled records only. - \[ \]
Save/reload settlement and reminder status.

**Definition of done:** A pending settlement can be paid, its status
changes, the outstanding balance updates and the change survives
restart.

## Milestone 7 --- Reference tools

**Member 4 leads; Member 1 integrates screens** - \[ \] Add local
university/area cost reference data. - \[ \] Show estimate categories
and total. - \[ \] Clearly label sample versus researched data. - \[ \]
Add local currency-rate data. - \[ \] Convert amounts using stored
rates. - \[ \] Show source and last-updated date. - \[ \] Add language
selector and predefined UI translations if time permits. - \[ \] Test
unsupported area/currency cases.

**Definition of done:** The app can show an area estimate and convert an
amount offline using stored data, with a clear reference-only notice.

## Milestone 8 --- Generative AI integration

**Member 4 leads; all members provide a useful analysis scenario** - \[
\] Choose an AI provider and read its current API documentation. - \[ \]
Create local `config.txt` from `config.example.txt`. - \[ \] Keep
`config.txt` out of Git. - \[ \] Implement
`AIHelper.ask(String prompt)`. - \[ \] Use `HttpURLConnection`. - \[ \]
Parse the provider's response using the approach allowed by the
assignment. - \[ \] Throw `AIServiceException` for missing key, network
failure, non-2xx response or malformed reply. - \[ \] Create a prompt
from calculated group spending summaries. - \[ \] Display the generated
response. - \[ \] Log every response displayed to the user in
`ai_log.txt`. - \[ \] Test fallback with no key/internet.

**Definition of done:** AI produces a useful insight from real demo
records, and the rest of the application still works when AI is
unavailable.

## Milestone 9 --- GUI integration and validation

**Member 1 coordinates; all members test** - \[ \] Connect each screen
to backend service methods. - \[ \] Keep financial calculations out of
GUI event handlers. - \[ \] Add input validation and readable error
messages. - \[ \] Confirm all core screens are reachable. - \[ \]
Confirm role/access checks. - \[ \] Test window resizing and long
text. - \[ \] Test multilingual characters if implemented. - \[ \]
Ensure no feature is represented by a button that does nothing.

**Definition of done:** A user can complete the core journey entirely
through the GUI.

## Milestone 10 --- Final test, report and demo

**All members** - \[ \] Run all tests in
`06-testing-and-integration.md`. - \[ \] Search source code for
prohibited collection usage. - \[ \] Confirm all files are included in
the final project ZIP except secrets. - \[ \] Confirm the app works from
a clean clone. - \[ \] Complete the report using the official
template. - \[ \] Capture screenshots for every main feature. - \[ \]
Record the 5--7 minute video required by the supplied report template. -
\[ \] Ensure every member explains their own contribution. - \[ \]
Verify submission naming and deadline with the course portal/lecturer.

**Definition of done:** A clean checkout builds, runs, demonstrates the
core features and reloads saved data after restart.
