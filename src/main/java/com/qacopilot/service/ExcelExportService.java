package com.qacopilot.service;

import com.qacopilot.dto.Dtos.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;

@Service
public class ExcelExportService {
    public byte[] export(ExportRequest request) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            createRequirementSheet(workbook, request.requirement());
            createScenariosSheet(workbook, request.scenarios());
            createTestCasesSheet(workbook, request.testCases());
            createTraceabilitySheet(workbook, request.requirement(), request.scenarios(), request.testCases());
            createReviewNotesSheet(workbook, request.reviewNotes());
            workbook.write(output);
            return output.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Could not create the XLSX workbook", ex);
        }
    }

    private void createRequirementSheet(Workbook wb, RequirementDetails r) {
        Sheet sheet = wb.createSheet("Requirement Details");
        header(wb, sheet, "Section", "Details");
        row(sheet, "Issue Key", value(r.issueKey()));
        row(sheet, "Title", value(r.title()));
        row(sheet, "Jira URL", value(r.sourceUrl()));
        row(sheet, "Source Description", value(r.description()));
        row(sheet, "Explicit Requirements", join(r.explicitRequirements()));
        row(sheet, "Assumptions", join(r.assumptions()));
        row(sheet, "Risks", join(r.risks()));
        row(sheet, "Unclear Items", join(r.unclearItems()));
        autoSize(sheet, 2);
    }

    private void createScenariosSheet(Workbook wb, List<TestScenario> scenarios) {
        Sheet sheet = wb.createSheet("Test Scenarios");
        header(wb, sheet, "Scenario ID", "Title", "Description", "Type", "Requirement ID", "Priority");
        for (TestScenario s : nullSafeScenarios(scenarios)) {
            row(sheet, s.id(), s.title(), s.description(), s.type(), s.requirementIds(), s.priority());
        }
        autoSize(sheet, 6);
    }

    private void createTestCasesSheet(Workbook wb, List<TestCase> cases) {
        Sheet sheet = wb.createSheet("Test Cases");
        header(wb, sheet, "Test Case ID", "Scenario ID", "Title", "Preconditions", "Test Data",
                "Steps", "Expected Result", "Priority", "Type");
        for (TestCase c : nullSafeCases(cases)) {
            row(sheet, c.id(), c.scenarioId(), c.title(), c.preconditions(), c.testData(),
                    c.steps(), c.expectedResult(), c.priority(), c.type());
        }
        autoSize(sheet, 9);
    }

    private void createTraceabilitySheet(Workbook wb, RequirementDetails r,
                                         List<TestScenario> scenarios, List<TestCase> cases) {
        Sheet sheet = wb.createSheet("Requirement Traceability");
        header(wb, sheet, "Requirement ID", "Requirement", "Scenario IDs", "Test Case IDs");
        for (int i = 0; i < nullSafeRequirements(r.explicitRequirements()).size(); i++) {
            String reqId = "REQ-" + String.format("%03d", i + 1);
            StringBuilder scenarioIds = new StringBuilder();
            StringBuilder caseIds = new StringBuilder();
            for (TestScenario s : nullSafeScenarios(scenarios)) {
                if (reqId.equals(s.requirementIds())) {
                    if (scenarioIds.length() > 0) scenarioIds.append(", ");
                    scenarioIds.append(s.id());
                    for (TestCase c : nullSafeCases(cases)) {
                        if (s.id().equals(c.scenarioId())) {
                            if (caseIds.length() > 0) caseIds.append(", ");
                            caseIds.append(c.id());
                        }
                    }
                }
            }
            row(sheet, reqId, nullSafeRequirements(r.explicitRequirements()).get(i),
                    scenarioIds.toString(), caseIds.toString());
        }
        autoSize(sheet, 4);
    }

    private void createReviewNotesSheet(Workbook wb, List<Map<String, String>> notes) {
        Sheet sheet = wb.createSheet("Review Notes");
        header(wb, sheet, "Note ID", "Topic", "Note", "Status");
        for (Map<String, String> n : notes == null ? List.<Map<String, String>>of() : notes) {
            row(sheet, n.get("id"), n.get("topic"), n.get("note"), n.get("status"));
        }
        autoSize(sheet, 4);
    }

    private void header(Workbook wb, Sheet sheet, String... values) {
        Row row = sheet.createRow(0);
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.INDIGO.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setWrapText(true);
        for (int i = 0; i < values.length; i++) {
            Cell cell = row.createCell(i);
            cell.setCellValue(values[i]);
            cell.setCellStyle(style);
        }
        sheet.createFreezePane(0, 1);
        sheet.setAutoFilter(new CellRangeAddress(0, Math.max(0, sheet.getLastRowNum()), 0, values.length - 1));
    }

    private void row(Sheet sheet, String... values) {
        Row row = sheet.createRow(sheet.getLastRowNum() + 1);
        for (int i = 0; i < values.length; i++) {
            row.createCell(i).setCellValue(value(values[i]));
        }
    }

    private void autoSize(Sheet sheet, int columns) {
        for (int i = 0; i < columns; i++) sheet.setColumnWidth(i, Math.min(9000, Math.max(3000, sheet.getColumnWidth(i))));
    }

    private String join(List<String> values) {
        return values == null ? "" : String.join("\n", values);
    }

    private String value(String value) { return value == null ? "" : value; }
    private List<TestScenario> nullSafeScenarios(List<TestScenario> values) {
        return values == null ? List.of() : values;
    }
    private List<TestCase> nullSafeCases(List<TestCase> values) {
        return values == null ? List.of() : values;
    }
    private List<String> nullSafeRequirements(List<String> values) {
        return values == null ? List.of() : values;
    }
}
