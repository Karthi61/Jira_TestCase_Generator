package com.qacopilot.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qacopilot.dto.Dtos.RequirementDetails;
import com.qacopilot.dto.Dtos.JiraFetchRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class JiraClientService {
    private final ObjectMapper mapper;
    private final RequirementAnalysisService analysisService;

    @Value("${jira.base-url:}")
    private String configuredBaseUrl;
    @Value("${jira.username:}")
    private String username;
    @Value("${jira.api-token:}")
    private String apiToken;
    @Value("${jira.bearer-token:}")
    private String bearerToken;

    public JiraClientService(ObjectMapper mapper, RequirementAnalysisService analysisService) {
        this.mapper = mapper;
        this.analysisService = analysisService;
    }

    public RequirementDetails fetch(JiraFetchRequest request) {
        if (request == null || request.jiraUrl() == null || request.jiraUrl().isBlank()) {
            throw new IllegalArgumentException("A Jira issue URL or issue key is required");
        }
        String input = request.jiraUrl().trim();
        String issueKey = extractIssueKey(input);
        if (issueKey == null) {
            throw new IllegalArgumentException("Could not find a valid Jira issue key (for example, PAY-482)");
        }

        URI issueUri;
        String sourceUrl;
        try {
            if (input.matches("(?i)[A-Z][A-Z0-9]+-[0-9]+")) {
                String base = firstNonBlank(configuredBaseUrl, "");
                if (base.isBlank()) {
                    throw new IllegalStateException("Jira credentials/base URL are not configured. Set JIRA_BASE_URL and authentication variables.");
                }
                sourceUrl = base.replaceAll("/$", "") + "/browse/" + issueKey;
                issueUri = URI.create(base.replaceAll("/$", "") + "/rest/api/3/issue/" +
                        URLEncoder.encode(issueKey, StandardCharsets.UTF_8).replace("+", "%20") +
                        "?fields=summary,description,issuetype,status,labels,priority,acceptance");
            } else {
                URI uri = URI.create(input);
                String base = uri.getScheme() + "://" + uri.getAuthority();
                sourceUrl = uri.toString();
                issueUri = URI.create(base + "/rest/api/3/issue/" +
                        URLEncoder.encode(issueKey, StandardCharsets.UTF_8).replace("+", "%20") +
                        "?fields=summary,description,issuetype,status,labels,priority,acceptance");
            }
        } catch (IllegalArgumentException | IllegalStateException ex) {
            throw ex;
        }

        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(issueUri)
                    .timeout(Duration.ofSeconds(30))
                    .header("Accept", "application/json");
            if (!bearerToken.isBlank()) {
                builder.header("Authorization", "Bearer " + bearerToken);
            } else if (!username.isBlank() && !apiToken.isBlank()) {
                String basic = java.util.Base64.getEncoder()
                        .encodeToString((username + ":" + apiToken).getBytes(StandardCharsets.UTF_8));
                builder.header("Authorization", "Basic " + basic);
            } else {
                throw new IllegalStateException("Jira authentication is not configured. Set JIRA_USERNAME/JIRA_API_TOKEN or JIRA_BEARER_TOKEN.");
            }

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    builder.GET().build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("Jira returned HTTP " + response.statusCode() +
                        ". Check the issue URL, credentials, and Jira permissions.");
            }
            JsonNode root = mapper.readTree(response.body());
            JsonNode fields = root.path("fields");
            String title = fields.path("summary").asText("Untitled Jira issue");
            String description = textFromDescription(fields.path("description"));
            if (description.isBlank()) {
                description = title;
            }
            return analysisService.analyze(issueKey, title, description, sourceUrl);
        } catch (IllegalStateException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to retrieve Jira issue " + issueKey + ": " + ex.getMessage(), ex);
        }
    }

    private String extractIssueKey(String input) {
        Matcher matcher = Pattern.compile("(?i)([A-Z][A-Z0-9]+-[0-9]+)").matcher(input);
        return matcher.find() ? matcher.group(1).toUpperCase() : null;
    }

    private String textFromDescription(JsonNode description) {
        if (description == null || description.isMissingNode() || description.isNull()) return "";
        if (description.isTextual()) return description.asText();
        if (description.isArray()) {
            List<String> parts = new ArrayList<>();
            for (JsonNode node : description) appendText(node, parts);
            return String.join("\n", parts);
        }
        List<String> parts = new ArrayList<>();
        appendText(description, parts);
        return String.join("\n", parts);
    }

    private void appendText(JsonNode node, List<String> parts) {
        if (node.has("text")) parts.add(node.path("text").asText());
        if (node.isArray()) {
            for (JsonNode child : node) appendText(child, parts);
        } else if (node.has("content")) {
            appendText(node.path("content"), parts);
        }
    }

    private String firstNonBlank(String a, String b) {
        return a == null || a.isBlank() ? b : a;
    }
}
