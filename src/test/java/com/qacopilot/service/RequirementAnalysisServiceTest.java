package com.qacopilot.service;

import com.qacopilot.dto.Dtos.RequirementDetails;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RequirementAnalysisServiceTest {
    private final RequirementAnalysisService service = new RequirementAnalysisService();

    @Test
    void extractsAcceptanceCriteriaAndIdentifiesUnclearItems() {
        RequirementDetails result = service.analyze("PAY-482", "Checkout",
                "Acceptance criteria:\n• Guest can select a saved card\n• Expired cards cannot be selected",
                "https://example.atlassian.net/browse/PAY-482");

        assertEquals("PAY-482", result.issueKey());
        assertEquals(2, result.explicitRequirements().size());
        assertFalse(result.risks().isEmpty());
    }

    @Test
    void createsARequirementForAnEmptyDescription() {
        RequirementDetails result = service.analyze("PAY-1", "Story title", "", "");
        assertEquals(1, result.explicitRequirements().size());
        assertFalse(result.unclearItems().isEmpty());
    }
}
