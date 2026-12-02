package it.gov.pagopa.reward.controller;

import it.gov.pagopa.reward.dto.wallet.BeneficiaryCounterRequestDTO;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import reactor.core.publisher.Mono;

@RequestMapping("/reward/onboarding")
public interface OnboardingOutcomeCountersController {

  @PutMapping("/{initiativeId}/{userId}/counters")
  Mono<Void> processOnboardingOutcome(@PathVariable("initiativeId") String initiativeId,
                                      @PathVariable("userId") String userId, @RequestBody BeneficiaryCounterRequestDTO countersRequest);
}
