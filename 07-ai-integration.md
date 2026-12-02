# 07 --- Generative AI Integration

## 1. Purpose

The AI feature is called **SplitMate AI --- Group Financial Insights**.

It analyses a summary calculated by the Java backend and generates a
plain-language explanation with practical budgeting suggestions.

Examples: - Explain the group's largest spending categories. - Compare
current and previous month totals. - Highlight a category that has
increased substantially. - Suggest a realistic budgeting action. -
Summarise a group's financial activity.

## 2. Keep calculations in Java

Java must calculate: - Total expenses. - Category totals. -
Month-to-month percentage changes. - Expense shares. - Outstanding
balances. - Settlement reliability.

GenAI should explain these already-calculated facts. Do not ask the AI
to calculate who owes whom or to determine the authoritative balance.

## 3. Request flow

``` text
Student clicks "Generate Insights"
            |
            v
Java service gathers authorised group records
            |
            v
Java calculates a compact spending summary
            |
            v
AIHelper.ask(prompt)
            |
            v
AIHelper reads config.txt and calls provider using HttpURLConnection
            |
            v
AIHelper reads and parses provider response
            |
       +----+----+
       |         |
     Success   Failure
       |         |
       v         v
Display AI    Throw AIServiceException
response      and catch it in service/UI
       |         |
       v         v
Append to      Show clear fallback message
ai_log.txt     and keep app usable
```

## 4. Required helper contract

``` java
public class AIHelper {

    public String ask(String prompt) throws AIServiceException {
        // 1. Read local config.
        // 2. Validate API key and endpoint.
        // 3. Open HttpURLConnection.
        // 4. Configure method, headers and timeouts.
        // 5. Send request body.
        // 6. Read success/error response.
        // 7. Parse generated text.
        // 8. Return generated text.
        // 9. Convert failures to AIServiceException.
    }
}
```

All AI requests must go through this method. Do not create separate HTTP
calls in GUI classes or other services.

## 5. Provider-specific implementation

The exact endpoint, model, authentication header, JSON request body and
response structure depend on the AI provider selected by the team. Do
not copy an endpoint or JSON schema from an unrelated tutorial.

Before coding: - \[ \] Select one provider. - \[ \] Read its current
official API documentation. - \[ \] Confirm the endpoint and model. - \[
\] Confirm request and response JSON structures. - \[ \] Confirm the
provider's data handling and usage limits. - \[ \] Store the key only in
local `config.txt`. - \[ \] Test the request outside the GUI first.

The assignment asks for JSON construction/parsing with String methods
such as `indexOf` and `substring`, without external libraries for that
task. Follow that requirement unless the lecturer explicitly approves a
different approach. Be careful: basic String parsing is fragile if the
response contains escaped quotes or nested JSON. Test the exact provider
response format.

## 6. Configuration

Commit only `config.example.txt`:

``` text
AI_API_KEY=YOUR_KEY_GOES_HERE
AI_API_URL=YOUR_PROVIDER_DOCUMENTED_ENDPOINT
AI_MODEL=YOUR_PROVIDER_MODEL
```

Each developer creates a local `config.txt`. Add `config.txt` to
`.gitignore`.

Never: - Hardcode the API key in Java. - Commit a real key. - Print the
key in logs. - Send the key to the AI model as part of the prompt. - Put
a key in screenshots or the demo video.

If a key is accidentally committed, revoke/rotate it with the provider
immediately. Deleting it in a later commit is not sufficient.

## 7. Suggested prompt template

The Java backend should insert calculated values into a prompt similar
to:

``` text
You are SplitMate AI, a helpful budgeting assistant for university students.

Analyse the following group expense summary.
Use only the facts provided. Do not invent prices, transactions,
exchange rates or payment statuses.

Group: Apartment Demo
Period: December 2026
Total expenses: MYR 1200.00
Previous period total: MYR 950.00

Category totals:
Food: MYR 600.00
Rent: MYR 400.00
Utilities: MYR 120.00
Transport: MYR 80.00

Please:
1. Summarise the group's spending.
2. Identify the largest category.
3. Explain the change from the previous period.
4. Give two practical, non-judgmental budgeting suggestions.
5. State that this is informational guidance, not professional financial advice.
```

Do not include student passwords, API keys, exact home addresses,
private messages or unnecessary identifying information.

## 8. AI fallback

Catch the custom exception where the feature is called:

``` java
try {
    String reply = aiHelper.ask(prompt);
    // Display the reply.
    // Log the reply if it is actually shown to the user.
} catch (AIServiceException e) {
    // Display a clear message:
    // "AI insights are temporarily unavailable.
    // Your expense records and other features are still available."
}
```

The exact implementation should ensure the response is logged once when
displayed, not twice. The app must continue to support expense
recording, settlements, file loading and other non-AI features if the AI
service fails.

## 9. AI test checklist

-   [ ] Missing config file.
-   [ ] Missing API key.
-   [ ] Invalid API key.
-   [ ] No internet.
-   [ ] Provider returns non-success HTTP status.
-   [ ] Malformed/unexpected response.
-   [ ] Successful response.
-   [ ] Reply displayed in GUI.
-   [ ] Displayed reply appended to `ai_log.txt`.
-   [ ] No sensitive data in prompt or log.
-   [ ] Other application functions still work after AI failure.
