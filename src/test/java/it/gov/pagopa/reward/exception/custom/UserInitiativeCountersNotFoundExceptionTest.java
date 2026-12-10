package it.gov.pagopa.reward.exception.custom;

import it.gov.pagopa.reward.utils.RewardConstants;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UserInitiativeCountersNotFoundExceptionTest {

    @Test
    void testConstructorWithInitiativeId() {
        String initiativeId = "INITIATIVE_TEST_1";
        UserInitiativeCountersNotFoundException ex = new UserInitiativeCountersNotFoundException(initiativeId);

        assertEquals(RewardConstants.ExceptionCode.USER_COUNTERS_NOT_FOUND, ex.getCode());
        assertEquals(String.format(RewardConstants.ExceptionMessage.USER_COUNTERS_NOT_FOUND_MSG, initiativeId), ex.getMessage());
    }

    @Test
    void testConstructorWithCodeAndMessage() {
        String code = "CUSTOM_CODE";
        String message = "Custom error message";
        UserInitiativeCountersNotFoundException ex = new UserInitiativeCountersNotFoundException(code, message);

        assertEquals(code, ex.getCode());
        assertEquals(message, ex.getMessage());
    }
}

