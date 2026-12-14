package com.qacopilot.service;

import com.qacopilot.dto.Dtos.RequirementDetails;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class RequirementAnalysisService {
    public RequirementDetails analyze(String issueKey, String title, String description, String sourceUrl) {
        List<String> requirements = new ArrayList<>();
        if (description == null) description = "";
        String[] lines = description.split("\\R");
        for (String raw : lines) {
            String line = raw.replaceAll("^\\s*(?:[-*•]|\\d+[.)])\\s*", "").trim();
            if (line.isBlank() || line.matches("(?i)(as a|i want|so that|acceptance criteria|description|summary):?.*")
                    || line.length() < 12) continue;
            if (line.matches("(?i)^(.+)(must|should|shall|can|cannot|is required|has to).*$")) {
                requirements.add(line);
            }
        }
        if (requirements.isEmpty()) {
            for (String sentence : description.split("(?<=[.!?])\\s+")) {
                String clean = sentence.trim();
                if (clean.length() >= 12 && !clean.matches("(?i)^as a .*")) requirements.add(clean);
            }
        }
        if (requirements.isEmpty() && title != null && !title.isBlank()) {
            requirements.add("The system shall implement: " + title);
        }

        List<String> assumptions = new ArrayList<>();
        assumptions.add("The issue environment, test data, and permissions described by Jira are available.");
        assumptions.add("Valid input means the value is present, formatted, and authorized for the current actor.");
        if (title != null) assumptions.add("The story title is used as the primary behavior label.");

        List<String> risks = new ArrayList<>();
        String lower = (title + " " + description).toLowerCase(Locale.ROOT);
        if (lower.matches(".*(payment|checkout|billing|card|financial|transaction).*"))
            risks.add("Payment or financial behavior may require gateway, compliance, and data-security validation.");
        if (lower.matches(".*(email|notification|message).*"))
            risks.add("Delivery behavior may depend on external mail or notification services.");
        if (lower.matches(".*(performance|second|latency|concurrent|throughput).*"))
            risks.add("Performance claims must be verified in a representative test environment.");
        if (risks.isEmpty()) risks.add("Integration and environment dependencies may affect end-to-end behavior.");

        List<String> unclear = new ArrayList<>();
        if (!Pattern.compile("(?i)(acceptance criteria|must|should|shall|will|can|cannot|required)").matcher(description).find())
            unclear.add("The Jira description does not clearly identify acceptance criteria.");
        if (title == null || title.isBlank()) unclear.add("The Jira issue title is missing.");
        if (requirements.size() == 1) unclear.add("Only one explicit requirement was identified; confirm completeness with the product owner.");

        return new RequirementDetails(
                issueKey == null ? "" : issueKey,
                title == null ? "" : title,
                sourceUrl,
                description,
                requirements,
                assumptions,
                risks,
                unclear);
    }
}
