package it.gov.pagopa.reward.controller;

import it.gov.pagopa.common.web.exception.ErrorManager;
import it.gov.pagopa.common.web.exception.ValidationExceptionHandler;
import it.gov.pagopa.reward.config.ServiceExceptionConfig;
import it.gov.pagopa.reward.dto.wallet.BeneficiaryCounterRequestDTO;
import it.gov.pagopa.reward.service.lookup.OnboardingOutcomeMediatorService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

@WebFluxTest(controllers = {OnboardingOutcomeCountersController.class})
@Import({ServiceExceptionConfig.class, ErrorManager.class, ValidationExceptionHandler.class})
class OnboardingOutcomeCountersControllerImplTest {

    private static final String ONBOARDING_OUTCOME_PATH = "/reward/onboarding/{initiativeId}/{userId}/counters";
    private static final String INITIATIVE_ID = "INITIATIVE_ID";
    private static final String USER_ID = "USER_ID";
    private static final BeneficiaryCounterRequestDTO COUNTER_REQUEST_DTO = new BeneficiaryCounterRequestDTO(100_00L, null);

  @MockitoBean
  private OnboardingOutcomeMediatorService onboardingOutcomeMediatorService;

  @Autowired
  private WebTestClient webTestClient;

  @Test
  void shouldProcessOnboardingOutcome() {
    Mockito.when(onboardingOutcomeMediatorService.processOnboardingOutcome(INITIATIVE_ID, USER_ID, COUNTER_REQUEST_DTO))
        .thenReturn(Mono.empty());

    webTestClient.put()
        .uri(ONBOARDING_OUTCOME_PATH, INITIATIVE_ID, USER_ID)
        .bodyValue(COUNTER_REQUEST_DTO)
        .exchange()
        .expectStatus().isOk()
        .expectBody().isEmpty();

    Mockito.verify(onboardingOutcomeMediatorService, Mockito.only())
        .processOnboardingOutcome(INITIATIVE_ID, USER_ID, COUNTER_REQUEST_DTO);
  }

  @Test
  void shouldReturnBadRequestWhenBudgetIsNull() {
    webTestClient.put()
        .uri(ONBOARDING_OUTCOME_PATH, INITIATIVE_ID, USER_ID)
        .bodyValue(new BeneficiaryCounterRequestDTO(null, null))
        .exchange()
        .expectStatus().isBadRequest();

    Mockito.verifyNoInteractions(onboardingOutcomeMediatorService);
  }

  @Test
  void shouldReturnBadRequestWhenBudgetIsNegative() {
    webTestClient.put()
        .uri(ONBOARDING_OUTCOME_PATH, INITIATIVE_ID, USER_ID)
        .bodyValue(new BeneficiaryCounterRequestDTO(-100L, null))
        .exchange()
        .expectStatus().isBadRequest();

    Mockito.verifyNoInteractions(onboardingOutcomeMediatorService);
  }

  @Test
  void shouldReturnServerErrorWhenServiceFails() {
    Mockito.when(onboardingOutcomeMediatorService.processOnboardingOutcome(INITIATIVE_ID, USER_ID, COUNTER_REQUEST_DTO))
        .thenReturn(Mono.error(new RuntimeException("boom")));

    webTestClient.put()
        .uri(ONBOARDING_OUTCOME_PATH, INITIATIVE_ID, USER_ID)
        .bodyValue(COUNTER_REQUEST_DTO)
        .exchange()
        .expectStatus().is5xxServerError();

    Mockito.verify(onboardingOutcomeMediatorService, Mockito.only())
        .processOnboardingOutcome(INITIATIVE_ID, USER_ID, COUNTER_REQUEST_DTO);
  }
}
