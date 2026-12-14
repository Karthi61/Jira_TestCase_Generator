package com.qacopilot.service;

import com.qacopilot.dto.Dtos.*;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class TestGenerationService {
    public GenerationResult generate(RequirementDetails requirement) {
        List<TestScenario> scenarios = new ArrayList<>();
        List<TestCase> testCases = new ArrayList<>();
        List<String> requirements = requirement.explicitRequirements();
        if (requirements == null || requirements.isEmpty()) {
            requirements = List.of("The system shall implement the behavior described in " +
                    (requirement.title() == null || requirement.title().isBlank() ? "the Jira issue" : requirement.title()));
        }

        int scenarioNumber = 1;
        for (int i = 0; i < requirements.size(); i++) {
            String req = requirements.get(i);
            String reqId = "REQ-" + String.format("%03d", i + 1);
            String scenarioId = "SC-" + String.format("%03d", scenarioNumber++);
            String lower = req.toLowerCase(Locale.ROOT);
            String type = lower.contains("invalid") || lower.contains("expired") || lower.contains("cannot")
                    || lower.contains("fail") || lower.contains("declin") ? "Negative" : "Functional";
            String title = humanize("Verify " + stripPrefix(req));
            scenarios.add(new TestScenario(scenarioId, title, "Validate: " + req, type, reqId, priorityFor(req)));
            addPositiveAndNegativeTestCases(testCases, scenarioId, reqId, req, requirement);
        }

        List<Map<String, String>> reviewNotes = new ArrayList<>();
        reviewNotes.add(note("REVIEW-001", "Requirement completeness",
                "Confirm that all Jira acceptance criteria were included.", "Open"));
        reviewNotes.add(note("REVIEW-002", "Test environment",
                "Confirm test accounts, data, integrations, and permissions before execution.", "Open"));
        for (String item : nullSafe(requirement.unclearItems())) {
            reviewNotes.add(note("REVIEW-" + String.format("%03d", reviewNotes.size() + 1),
                    "Unclear item", item, "Open"));
        }
        return new GenerationResult(requirement, scenarios, testCases, reviewNotes);
    }

    private void addPositiveAndNegativeTestCases(List<TestCase> testCases, String scenarioId,
                                                  String reqId, String requirement, RequirementDetails details) {
        int n = testCases.size() + 1;
        String lower = requirement.toLowerCase(Locale.ROOT);

        String positiveTitle = "Happy path: " + humanize(stripPrefix(requirement));
        String positiveSteps = "1. Open the relevant " + details.title() + " flow.\n"
                + "2. Prepare valid test data for " + reqId + ".\n"
                + "3. Perform the requirement's expected action.\n"
                + "4. Observe the system result and persistence.";
        testCases.add(new TestCase("TC-" + String.format("%03d", n),
                scenarioId, positiveTitle,
                "Test data and required permissions are available; the application is reachable.",
                "Valid representative values for: " + stripPrefix(requirement),
                positiveSteps,
                "The action succeeds and the outcome matches: " + requirement,
                "High", "Functional"));

        n++;
        String negativeTitle = "Invalid/unsupported path: " + humanize(stripPrefix(requirement));
        String testData = lower.contains("expired") ? "Expired card or expired status" :
                lower.contains("payment") ? "Declined or invalid payment data" :
                lower.contains("email") ? "Invalid or unavailable destination" : "Invalid, missing, or unsupported value";
        testCases.add(new TestCase("TC-" + String.format("%03d", n),
                scenarioId, negativeTitle,
                "Test environment is available and the precondition for " + scenarioId + " is met.",
                testData,
                "1. Open the relevant flow.\n"
                        + "2. Substitute the invalid/unsupported test data.\n"
                        + "3. Submit the action.\n"
                        + "4. Verify validation and no unintended state change.",
                "The system rejects the input clearly, preserves data where applicable, and does not perform the requirement incorrectly.",
                "High", "Negative"));
    }

    private String priorityFor(String requirement) {
        String lower = requirement.toLowerCase(Locale.ROOT);
        return lower.contains("payment") || lower.contains("security") || lower.contains("card") ? "High" : "Medium";
    }

    private String stripPrefix(String text) {
        return text.replaceAll("(?i)^the system (shall|should|must|can)\\s*", "").trim();
    }

    private String humanize(String text) {
        if (text.length() < 2) return text;
        text = text.replaceAll("\\s+", " ").trim();
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private Map<String, String> note(String id, String topic, String note, String status) {
        Map<String, String> result = new LinkedHashMap<>();
        result.put("id", id);
        result.put("topic", topic);
        result.put("note", note);
        result.put("status", status);
        return result;
    }

    private List<String> nullSafe(List<String> values) {
        return values == null ? List.of() : values;
    }
}
