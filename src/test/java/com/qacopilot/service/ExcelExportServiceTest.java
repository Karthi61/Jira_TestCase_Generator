package com.qacopilot.service;

import com.qacopilot.dto.Dtos.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ExcelExportServiceTest {
    @Test
    void exportsAllRequiredSheets() throws Exception {
        RequirementDetails requirement = new RequirementDetails("PAY-1", "Title", "",
                "Description", List.of("Requirement"), List.of(), List.of(), List.of());
        TestScenario scenario = new TestScenario("SC-001", "Scenario", "Description",
                "Functional", "REQ-001", "High");
        TestCase testCase = new TestCase("TC-001", "SC-001", "Case", "Precondition",
                "Data", "1. Step", "Result", "High", "Functional");
        ExportRequest request = new ExportRequest(requirement, List.of(scenario),
                List.of(testCase), List.of(Map.of("id", "REVIEW-001", "topic", "Topic",
                        "note", "Note", "status", "Open")));

        byte[] bytes = new ExcelExportService().export(request);
        assertTrue(bytes.length > 100);
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            assertEquals(5, workbook.getNumberOfSheets());
            assertNotNull(workbook.getSheet("Requirement Details"));
            assertNotNull(workbook.getSheet("Test Scenarios"));
            assertNotNull(workbook.getSheet("Test Cases"));
            assertNotNull(workbook.getSheet("Requirement Traceability"));
            assertNotNull(workbook.getSheet("Review Notes"));
        }
    }
}
