# SplitMate

## AI-Powered Group Expense & Cost-of-Living Manager for International University Students

**Track:** Fintech & Personal Finance\
**Project type:** Java backend + graphical user interface (GUI)\
**Team size:** 4 students

SplitMate helps international university students living in shared or
off-campus accommodation record shared expenses, calculate each person's
share, track settlements, view payment reminders, compare spending with
stored cost-of-living estimates, convert currencies using saved
reference rates, and request AI-generated financial insights.

> **Important:** This repository is a project plan and implementation
> guide. It is not a completed application. Build and test each
> milestone before moving to the next one.

## 1. Project goals

1.  Make shared expenses between roommates easier to record and split.
2.  Make outstanding balances and settlement history transparent.
3.  Help international students understand local living costs using a
    clearly labelled, locally stored reference dataset.
4.  Provide basic currency conversion using stored reference exchange
    rates.
5.  Use Generative AI to explain spending patterns and suggest practical
    budgeting actions.

## 2. Main user journey

1.  A student registers and chooses their university, city/area, home
    currency and interface language.
2.  The student creates a household/group and adds registered members.
3.  A group member records an expense, identifies who paid, selects the
    participants and chooses equal or custom splitting.
4.  SplitMate calculates each participant's share and creates settlement
    records.
5.  Members record/confirm settlements. The application displays pending
    and overdue items.
6.  Students can view stored area cost estimates and convert prices
    using saved reference rates.
7.  SplitMate AI can analyse a summary of the group's recorded expenses
    and generate insights.

## 3. Recommended MVP (build this first)

**Required core:** - Registration/login (demonstration-level
authentication; do not store real passwords in plain text in a
production system). - Create groups and add members. - Record expenses
and split equally. - View each member's balance and outstanding
settlements. - Mark/confirm a settlement. - Save all data to `.txt`
files and reload it after restart. - GUI connected to the Java
backend. - At least one inheritance hierarchy with overridden methods. -
Custom exceptions that are thrown and caught. - One working Generative
AI feature routed through `AIHelper.ask(String prompt)` with an
`AIServiceException` fallback.

**Add after the MVP works:** - Custom split amounts. - Payment
reminders. - Settlement reliability history. - Stored cost-of-living
estimates by university area. - Stored-rate currency converter. -
Multiple interface languages.

Do not attempt every optional feature before the core expense and
settlement flow is reliable.

## 4. Non-negotiable course restrictions

-   All business logic, validation, calculations, file I/O and exception
    handling must be in Java.
-   A GUI is required. A console-only application is not accepted.
-   Use plain Java arrays to store objects, with a separate integer
    counter for each array.
-   Do not use `ArrayList`, `LinkedList`, `HashMap`, `HashSet`,
    `Vector`, `Queue`, `Collections`, streams-to-collections, or another
    Java Collections Framework type to store project objects.
-   Inheritance and polymorphism must be demonstrated.
-   Custom exception classes must be thrown and caught.
-   All application data must be saved to text files and restored after
    restarting.
-   Route every AI request through `AIHelper.ask(String prompt)`.
-   The AI helper must use `HttpURLConnection`, read its API key from
    `config.txt`, and throw `AIServiceException` when it cannot complete
    a request.
-   Log every AI reply displayed to a user in `ai_log.txt`.
-   Keep the real API key out of source code and GitHub.

`Scanner` is not a collection and is allowed for console input if your
lecturer separately requires a text menu. The supplied report template
requires a GUI; confirm with your lecturer whether a Scanner menu is
also required by the course assignment.

## 5. Suggested technology

-   Java backend.
-   JavaFX GUI (recommended) or another GUI technology approved by the
    team/lecturer.
-   NetBeans or another Java IDE.
-   Text files for persistence.
-   `HttpURLConnection` for the AI API call.
-   Git and GitHub for collaboration.

Use one Java version and one GUI framework consistently across the team.
Agree on this before creating the project.

## 6. Repository guide

  -----------------------------------------------------------------------------------
  File                                            Purpose
  ----------------------------------------------- -----------------------------------
  `docs/01-project-spec.md`                       Scope, users, features and business
                                                  rules

  `docs/02-team-work-plan.md`                     Four-member responsibilities and
                                                  Git workflow

  `docs/03-architecture-and-class-contracts.md`   Packages, classes, fields and
                                                  method contracts

  `docs/04-data-files-and-persistence.md`         Text-file formats and save/load
                                                  rules

  `docs/05-step-by-step-roadmap.md`               Ordered coding milestones

  `docs/06-testing-and-integration.md`            Integration order and test cases

  `docs/07-ai-integration.md`                     AI request flow, prompt design and
                                                  fallback

  `docs/08-report-and-demo-checklist.md`          Report and video evidence checklist
  -----------------------------------------------------------------------------------

## 7. How to start

1.  All four members read `docs/01-project-spec.md`.
2.  Agree on the Java version, GUI framework, package name and file
    formats.
3.  Assign the four roles in `docs/02-team-work-plan.md`.
4.  Create the project skeleton and shared class contracts before
    parallel coding.
5.  Follow `docs/05-step-by-step-roadmap.md` in order.
6.  Integrate and test after every milestone. Do not wait until the end
    to merge everyone's code.

## 8. Scope and data disclaimer

Cost-of-living figures and exchange rates in the project should be
treated as **reference estimates**, not live market data or guaranteed
prices. Store the source and last-updated date for each dataset. If the
team uses sample figures, label them clearly as sample/demo data.

SplitMate records and tracks settlements; it does not transfer money or
connect to banks. A student marking a settlement as paid is a record
within the application, not proof of a bank transfer.

The settlement reliability indicator is an in-app summary of recorded,
eligible payments. It is not a credit score and must not be used to
judge a person's overall character or financial status.
