package com.qacopilot.controller;

import com.qacopilot.dto.Dtos.*;
import com.qacopilot.service.*;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class ApiController {
    private final JiraClientService jiraClient;
    private final RequirementAnalysisService analysisService;
    private final TestGenerationService generationService;
    private final ExcelExportService exportService;

    public ApiController(JiraClientService jiraClient, RequirementAnalysisService analysisService,
                         TestGenerationService generationService, ExcelExportService exportService) {
        this.jiraClient = jiraClient;
        this.analysisService = analysisService;
        this.generationService = generationService;
        this.exportService = exportService;
    }

    @PostMapping("/jira/fetch")
    public RequirementDetails fetch(@RequestBody JiraFetchRequest request) {
        return jiraClient.fetch(request);
    }

    @PostMapping("/generate")
    public GenerationResult generate(@RequestBody RequirementRequest request) {
        if (request == null || request.description() == null || request.description().isBlank()) {
            throw new IllegalArgumentException("Requirement title and description are required");
        }
        RequirementDetails details = analysisService.analyze(request.issueKey(), request.title(),
                request.description(), "");
        return generationService.generate(details);
    }

    @PostMapping("/export")
    public ResponseEntity<byte[]> export(@RequestBody ExportRequest request) {
        if (request == null || request.requirement() == null) {
            throw new IllegalArgumentException("Export request is incomplete");
        }
        byte[] workbook = exportService.export(request);
        String key = request.requirement().issueKey();
        if (key == null || key.isBlank()) key = "QA";
        String filename = key + "-test-cases-" + LocalDate.now() + ".xlsx";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(workbook);
    }

    @GetMapping("/health")
    public java.util.Map<String, String> health() {
        return java.util.Map.of("status", "ok");
    }
}
