package it.gov.pagopa.reward.config;

import it.gov.pagopa.common.web.exception.ServiceException;
import it.gov.pagopa.common.web.exception.ServiceWithPayloadException;
import it.gov.pagopa.reward.exception.custom.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ServiceExceptionConfigTest {

    private final ServiceExceptionConfig config = new ServiceExceptionConfig();

    @Test
    void testServiceExceptionMapper() {
        Map<Class<? extends ServiceException>, HttpStatus> map = config.serviceExceptionMapper();

        assertNotNull(map);
        assertEquals(HttpStatus.PRECONDITION_FAILED, map.get(InvalidCounterVersionException.class));
        assertEquals(HttpStatus.PRECONDITION_FAILED, map.get(TransactionAlreadyProcessedException.class));
        assertEquals(HttpStatus.LOCKED, map.get(PendingCounterException.class));
        assertEquals(HttpStatus.BAD_REQUEST, map.get(UserInitiativeCountersNotFoundException.class));
        assertEquals(HttpStatus.BAD_REQUEST, map.get(FamilyIdRequiredException.class));
    }

    @Test
    void testServiceWithPayloadExceptionMapper() {
        Map<Class<? extends ServiceWithPayloadException>, HttpStatus> map = config.serviceWithPayloadExceptionMapper();

        assertNotNull(map);
        assertEquals(HttpStatus.FORBIDDEN, map.get(InitiativeNotActiveException.class));
        assertEquals(HttpStatus.NOT_FOUND, map.get(InitiativeNotFoundOrNotDiscountException.class));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, map.get(InitiativeNotInContainerException.class));
        assertEquals(HttpStatus.BAD_REQUEST, map.get(ProductTypeNotValidException.class));
    }
}

