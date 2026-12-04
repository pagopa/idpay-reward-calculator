package it.gov.pagopa.reward.service.lookup;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.gov.pagopa.reward.dto.wallet.BeneficiaryCounterRequestDTO;
import it.gov.pagopa.reward.exception.custom.FamilyIdRequiredException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.mongodb.client.result.UpdateResult;

import it.gov.pagopa.reward.connector.repository.primary.UserInitiativeCountersRepository;
import it.gov.pagopa.reward.dto.InitiativeConfig;
import it.gov.pagopa.reward.dto.build.InitiativeGeneralDTO;
import it.gov.pagopa.reward.service.reward.RewardContextHolderService;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class OnboardingOutcomeMediatorServiceImplTest {

  @Mock private UserInitiativeCountersRepository countersRepository;
  @Mock private RewardContextHolderService rewardContextHolderService;

  private OnboardingOutcomeMediatorServiceImpl sut;

  @BeforeEach
  void setUp() {
    sut = new OnboardingOutcomeMediatorServiceImpl(
        countersRepository,
        rewardContextHolderService);
  }

  @Test
  void shouldCreatePersonCounterWhenPF() {
    InitiativeConfig cfg = InitiativeConfig.builder().beneficiaryType(InitiativeGeneralDTO.BeneficiaryTypeEnum.PF).build();

    when(rewardContextHolderService.getInitiativeConfig("I2")).thenReturn(Mono.just(cfg));
    when(countersRepository.createIfNotExists("U2", InitiativeGeneralDTO.BeneficiaryTypeEnum.PF, "I2", 100_00L))
        .thenReturn(Mono.just(UpdateResult.acknowledged(1, 0L, null)));

    StepVerifier.create(sut.processOnboardingOutcome("I2", "U2", new BeneficiaryCounterRequestDTO(100_00L, null)))
        .verifyComplete();

    verify(countersRepository).createIfNotExists("U2", InitiativeGeneralDTO.BeneficiaryTypeEnum.PF, "I2", 100_00L);
  }

  @Test
  void shouldCreateFamilyCounterWhenNF() {
    InitiativeConfig cfg = InitiativeConfig.builder().beneficiaryType(InitiativeGeneralDTO.BeneficiaryTypeEnum.NF).build();

    when(rewardContextHolderService.getInitiativeConfig("I4")).thenReturn(Mono.just(cfg));
    when(countersRepository.createIfNotExists("FAM_NEW", InitiativeGeneralDTO.BeneficiaryTypeEnum.NF, "I4", 100_00L))
        .thenReturn(Mono.just(UpdateResult.acknowledged(1, 0L, null)));

    StepVerifier.create(sut.processOnboardingOutcome("I4", "U4", new BeneficiaryCounterRequestDTO(100_00L, "FAM_NEW")))
        .verifyComplete();

    verify(countersRepository).createIfNotExists("FAM_NEW", InitiativeGeneralDTO.BeneficiaryTypeEnum.NF, "I4", 100_00L);
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"   "})
  void shouldThrowFamilyIdRequiredWhenNFAndFamilyIdMissing(String familyId) {
    InitiativeConfig cfg = InitiativeConfig.builder().beneficiaryType(InitiativeGeneralDTO.BeneficiaryTypeEnum.NF).build();

    when(rewardContextHolderService.getInitiativeConfig("I6")).thenReturn(Mono.just(cfg));

    StepVerifier.create(sut.processOnboardingOutcome("I6", "U6", new BeneficiaryCounterRequestDTO(100_00L, familyId)))
        .expectError(FamilyIdRequiredException.class)
        .verify();

    verify(countersRepository, never()).createIfNotExists(any(), any(), any(), anyLong());
  }

  @Test
  void shouldNotCreateCounterOnMissingInitiativeConfig() {
    when(rewardContextHolderService.getInitiativeConfig("I5")).thenReturn(Mono.empty());

    StepVerifier.create(sut.processOnboardingOutcome("I5", "U5", new BeneficiaryCounterRequestDTO(100_00L, null)))
        .expectError(IllegalArgumentException.class)
        .verify();

    verify(countersRepository, never()).createIfNotExists(any(), any(), any(), anyLong());
  }

  @Test
  void shouldPropagateErrorWhenCreateFails() {
    InitiativeConfig cfg = InitiativeConfig.builder().beneficiaryType(InitiativeGeneralDTO.BeneficiaryTypeEnum.PF).build();

    when(rewardContextHolderService.getInitiativeConfig("I7")).thenReturn(Mono.just(cfg));
    when(countersRepository.createIfNotExists("U7", InitiativeGeneralDTO.BeneficiaryTypeEnum.PF, "I7", 100_00L))
        .thenReturn(Mono.error(new RuntimeException("boom")));

    StepVerifier.create(sut.processOnboardingOutcome("I7", "U7", new BeneficiaryCounterRequestDTO(100_00L, null)))
        .expectError(RuntimeException.class)
        .verify();
  }
}
