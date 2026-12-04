package it.gov.pagopa.reward.exception.custom;

import it.gov.pagopa.reward.utils.RewardConstants;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FamilyIdRequiredExceptionTest {

    @Test
    void testConstructorWithInitiativeId() {
        String initiativeId = "INITIATIVE_TEST_1";
        FamilyIdRequiredException ex = new FamilyIdRequiredException(initiativeId);

        assertEquals(RewardConstants.ExceptionCode.FAMILY_ID_REQUIRED, ex.getCode());
        assertEquals(String.format(RewardConstants.ExceptionMessage.FAMILY_ID_REQUIRED_MSG, initiativeId), ex.getMessage());
    }

    @Test
    void testConstructorWithCodeAndMessage() {
        String code = "CUSTOM_CODE";
        String message = "Custom error message";
        FamilyIdRequiredException ex = new FamilyIdRequiredException(code, message);

        assertEquals(code, ex.getCode());
        assertEquals(message, ex.getMessage());
    }
}

