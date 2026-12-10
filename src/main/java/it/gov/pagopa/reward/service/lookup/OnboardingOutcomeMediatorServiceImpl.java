package it.gov.pagopa.reward.service.lookup;

import it.gov.pagopa.reward.connector.repository.primary.UserInitiativeCountersRepository;
import it.gov.pagopa.reward.dto.build.InitiativeGeneralDTO;
import it.gov.pagopa.reward.dto.wallet.BeneficiaryCounterRequestDTO;
import it.gov.pagopa.reward.exception.custom.FamilyIdRequiredException;
import it.gov.pagopa.reward.service.reward.RewardContextHolderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Mono;

@Service
@Slf4j
public class OnboardingOutcomeMediatorServiceImpl implements OnboardingOutcomeMediatorService {

  private final UserInitiativeCountersRepository userInitiativeCountersRepository;
  private final RewardContextHolderService rewardContextHolderService;

  public OnboardingOutcomeMediatorServiceImpl(
      UserInitiativeCountersRepository userInitiativeCountersRepository,
      RewardContextHolderService rewardContextHolderService) {
    this.userInitiativeCountersRepository = userInitiativeCountersRepository;
    this.rewardContextHolderService = rewardContextHolderService;
  }

  @Override
  public Mono<Void> processOnboardingOutcome(String initiativeId, String userId, BeneficiaryCounterRequestDTO countersRequest) {
    return rewardContextHolderService.getInitiativeConfig(initiativeId)
        .switchIfEmpty(Mono.error(new IllegalArgumentException(
            "Cannot find initiative having id %s".formatted(initiativeId))))
        .flatMap(initiativeConfig -> {
          InitiativeGeneralDTO.BeneficiaryTypeEnum bType = initiativeConfig.getBeneficiaryType();
          String entityId = resolveEntityId(initiativeId, userId, bType, countersRequest);

          return userInitiativeCountersRepository.createIfNotExists(
                  entityId, bType, initiativeId, countersRequest.getBeneficiaryBudgetCents())
              .then();
        })
        .doOnError(e -> log.error(
            "[ONBOARDING_OUTCOME] Error while creating user initiative counter for initiative {} and user {}",
            initiativeId, userId, e));
  }

  private String resolveEntityId(String initiativeId, String userId, InitiativeGeneralDTO.BeneficiaryTypeEnum bType, BeneficiaryCounterRequestDTO countersRequest) {
    if (InitiativeGeneralDTO.BeneficiaryTypeEnum.NF.equals(bType)) {
      if (!StringUtils.hasText(countersRequest.getFamilyId())) {
        throw new FamilyIdRequiredException(initiativeId);
      }
      return countersRequest.getFamilyId();
    }
    return userId;
  }

}