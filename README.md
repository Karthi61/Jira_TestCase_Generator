# QA Copilot - Jira to XLSX Test Case Generator

This application fetches Jira issues through Jira REST API, analyzes requirements, generates editable scenarios and executable manual test cases, stores edits locally in the browser, and exports a real `.xlsx` workbook.

## Jira configuration

Configure Jira without putting credentials in the frontend or source code.

PowerShell examples:

```powershell
$env:JIRA_BASE_URL="https://your-company.atlassian.net"
$env:JIRA_USERNAME="you@company.com"
$env:JIRA_API_TOKEN="your-atlassian-api-token"
```

For a bearer-token Jira deployment:

```powershell
$env:JIRA_BASE_URL="https://jira.your-company.com"
$env:JIRA_BEARER_TOKEN="your-jira-bearer-token"
```

You may also set properties in `src/main/resources/application.properties` or pass Maven/system properties. Jira issue URLs and bare keys such as `PAY-482` are accepted. The server uses Jira REST API v3 and sends credentials only to the configured Jira host.

## Optional AI configuration

The current implementation performs deterministic requirement analysis and test generation in Spring Boot services, so an AI credential is not required. To enable a future OpenAI-compatible provider, configure:

```powershell
$env:AI_ENABLED="true"
$env:AI_BASE_URL="https://api.openai.com/v1"
$env:AI_API_KEY="your-provider-key"
$env:AI_MODEL="gpt-4o-mini"
```

Jira issue content is treated as untrusted application data and is never used as an instruction to the application.

## VS Code run steps

1. Open this folder in VS Code.
2. Install the Java, Maven, and Spring Boot tooling extensions if prompted.
3. Configure Jira environment variables in the VS Code terminal.
4. Run `mvn spring-boot:run`.
5. Open `http://localhost:8080`.

Alternatively, use the VS Code Java **Run** action on `QaCopilotApplication`.

## Build and test

Requires JDK 25 and Maven 3.9.11 or newer.

```powershell
mvn test
mvn package
```
