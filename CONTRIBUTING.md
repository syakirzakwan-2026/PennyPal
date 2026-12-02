# Contributing to SplitMate

## Before coding

1.  Read the project README and relevant docs.
2.  Check the team task allocation.
3.  Confirm the shared class and file-format contracts.
4.  Pull the latest `main`.

## Branching

Create a branch for each feature. Use names such as: -
`feature/student-registration` - `feature/expense-splitting` -
`feature/settlement-tracking` - `feature/ai-insights`

## Code rules

-   Use plain arrays and counters for stored project objects.
-   Do not use Java Collections Framework classes to store objects.
-   Keep business logic out of GUI event handlers.
-   Validate inputs and throw the agreed custom exceptions.
-   Save and reload data through `FileManager`.
-   Do not hardcode API keys.
-   Comment classes and important methods.
-   Use consistent names and formatting.

## Pull request checklist

-   [ ] The project compiles.
-   [ ] Relevant tests pass.
-   [ ] No prohibited collection storage.
-   [ ] No API key or private data included.
-   [ ] File format or method signature changes are documented.
-   [ ] Existing core flow still works.
-   [ ] Another member reviewed the change.
