package com.qacopilot.dto;

import java.util.List;
import java.util.Map;

public class Dtos {
    public record JiraFetchRequest(String jiraUrl) {}
    public record RequirementRequest(String issueKey, String title, String description) {}
    public record RequirementDetails(String issueKey, String title, String sourceUrl, String description,
                                     List<String> explicitRequirements, List<String> assumptions,
                                     List<String> risks, List<String> unclearItems) {}
    public record TestScenario(String id, String title, String description, String type,
                               String requirementIds, String priority) {}
    public record TestCase(String id, String scenarioId, String title, String preconditions,
                           String testData, String steps, String expectedResult, String priority, String type) {}
    public record GenerationResult(RequirementDetails requirement, List<TestScenario> scenarios,
                                   List<TestCase> testCases, List<Map<String, String>> reviewNotes) {}
    public record ExportRequest(RequirementDetails requirement, List<TestScenario> scenarios,
                                List<TestCase> testCases, List<Map<String, String>> reviewNotes) {}
}
