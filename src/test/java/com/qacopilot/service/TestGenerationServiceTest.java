package com.qacopilot.service;

import com.qacopilot.dto.Dtos.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TestGenerationServiceTest {
    private final TestGenerationService service = new TestGenerationService();

    @Test
    void generatesUniqueScenariosAndTwoExecutableCasesPerRequirement() {
        RequirementDetails requirement = new RequirementDetails(
                "PAY-482", "Saved card checkout", "https://example/browse/PAY-482",
                "Guest can use a saved card. Expired cards cannot be selected.",
                List.of("Guest can use a saved card", "Expired cards cannot be selected"),
                List.of("Valid environment"), List.of("Payment gateway risk"), List.of());

        GenerationResult result = service.generate(requirement);

        assertEquals(2, result.scenarios().size());
        assertEquals(4, result.testCases().size());
        assertEquals(4, result.testCases().stream().map(c -> c.id()).distinct().count());
        assertTrue(result.testCases().stream().allMatch(c -> c.steps().contains("1.")));
    }
}
