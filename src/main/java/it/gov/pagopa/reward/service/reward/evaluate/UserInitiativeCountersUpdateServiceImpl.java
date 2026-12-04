package it.gov.pagopa.reward.service.reward.evaluate;

import it.gov.pagopa.reward.dto.InitiativeConfig;
import it.gov.pagopa.reward.dto.build.InitiativeGeneralDTO;
import it.gov.pagopa.reward.dto.mapper.trx.BaseTransactionProcessed2LastTrxInfoDTOMapper;
import it.gov.pagopa.reward.dto.mapper.trx.RewardCountersMapper;
import it.gov.pagopa.reward.dto.trx.LastTrxInfoDTO;
import it.gov.pagopa.reward.dto.trx.RefundInfo;
import it.gov.pagopa.reward.dto.trx.Reward;
import it.gov.pagopa.reward.dto.trx.RewardTransactionDTO;
import it.gov.pagopa.reward.enums.OperationType;
import it.gov.pagopa.reward.exception.custom.UserInitiativeCountersNotFoundException;
import it.gov.pagopa.reward.model.counters.Counters;
import it.gov.pagopa.reward.model.counters.UserInitiativeCounters;
import it.gov.pagopa.reward.model.counters.UserInitiativeCountersWrapper;
import it.gov.pagopa.reward.service.reward.RewardContextHolderService;
import it.gov.pagopa.reward.utils.RewardConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static it.gov.pagopa.reward.dto.mapper.trx.RewardCountersMapper.resolveProductTypeCapCents;

@Slf4j
@Service
public class UserInitiativeCountersUpdateServiceImpl implements UserInitiativeCountersUpdateService {

    //region getter's for constants due to allow Drools recognize and obtain them
    @SuppressWarnings("unused")
    public static DateTimeFormatter getDayDateFormatter() {
        return RewardConstants.dayDateFormatter;
    }

    @SuppressWarnings("unused")
    public static DateTimeFormatter getWeekDateFormatter() {
        return RewardConstants.weekDateFormatter;
    }

    @SuppressWarnings("unused")
    public static DateTimeFormatter getMonthDateFormatter() {
        return RewardConstants.monthDateFormatter;
    }

    @SuppressWarnings("unused")
    public static DateTimeFormatter getYearDateFormatter() {
        return RewardConstants.yearDateFormatter;
    }
    //endregion

    private final RewardContextHolderService rewardContextHolderService;
    private final RewardCountersMapper rewardCountersMapper;
    private final BaseTransactionProcessed2LastTrxInfoDTOMapper baseTransactionProcessed2LastTrxInfoDTOMapper;
    private final Duration lastTrxExpired;

    private final List<String> justTrxCountRejectionReason = List.of(RewardConstants.InitiativeTrxConditionOrder.TRXCOUNT.getRejectionReason());

    public UserInitiativeCountersUpdateServiceImpl(RewardContextHolderService rewardContextHolderService,
                                                   RewardCountersMapper rewardCountersMapper,
                                                   BaseTransactionProcessed2LastTrxInfoDTOMapper baseTransactionProcessed2LastTrxInfoDTOMapper, @Value("${app.trx-counters.lastTrxExpired}") String lastTrxExpired) {
        this.rewardContextHolderService = rewardContextHolderService;
        this.rewardCountersMapper = rewardCountersMapper;
        this.baseTransactionProcessed2LastTrxInfoDTOMapper = baseTransactionProcessed2LastTrxInfoDTOMapper;
        this.lastTrxExpired = Duration.parse(lastTrxExpired);
    }

    @Override
    public Mono<RewardTransactionDTO> update(UserInitiativeCountersWrapper userInitiativeCountersWrapper, RewardTransactionDTO ruleEngineResult) {
        return Flux.fromIterable(ruleEngineResult.getRewards().values())
                        .flatMap(reward -> {
                            String initiativeId = reward.getInitiativeId();
                            capRewardToEffectiveAmount(ruleEngineResult, reward, initiativeId);

                            return rewardContextHolderService.getInitiativeConfig(initiativeId)
                                    .doOnNext(initiativeConfig -> {
                                        boolean justTrxCountRejection = isJustTrxCountRejection(ruleEngineResult, initiativeId);

                                        UserInitiativeCounters initiativeCounter = Optional.ofNullable(userInitiativeCountersWrapper.getInitiatives().get(initiativeId))
                                                .orElseThrow(() -> new UserInitiativeCountersNotFoundException(initiativeId));

                                        if (isRefundedReward(initiativeId, ruleEngineResult) || isRewardedInitiative(reward) || justTrxCountRejection) {
                                            final Long previousRewards = ruleEngineResult.getRefundInfo() != null ? Optional.ofNullable(ruleEngineResult.getRefundInfo().getPreviousRewards().get(initiativeId)).map(RefundInfo.PreviousReward::getAccruedRewardCents).orElse(null) : null;
                                            applyTransactionCaps(reward, initiativeConfig, ruleEngineResult, previousRewards);
                                            evaluateInitiativeBudget(reward, initiativeCounter);
                                            initiativeCounter.setVersion(initiativeCounter.getVersion()+1L);
                                            initiativeCounter.setUpdateDate(LocalDateTime.now(ZoneOffset.UTC));
                                            updateCounters(initiativeCounter, ruleEngineResult.getOperationTypeTranscoded(), reward, previousRewards, ruleEngineResult.getAmountCents(), ruleEngineResult.getEffectiveAmountCents(), justTrxCountRejection);
                                            updateTemporalCounters(initiativeCounter, ruleEngineResult.getOperationTypeTranscoded(), reward, ruleEngineResult, previousRewards, initiativeConfig, justTrxCountRejection);
                                            updateLastTrxCounters(initiativeCounter, ruleEngineResult);
                                        }

                                        /* set RewardCounters in RewardTransactionDTO object */
                                        reward.setCounters(rewardCountersMapper.apply(initiativeCounter, ruleEngineResult));

                                        if (InitiativeGeneralDTO.BeneficiaryTypeEnum.NF.equals(initiativeConfig.getBeneficiaryType())) {
                                            reward.setFamilyId(initiativeCounter.getEntityId());
                                        }
                                    });
                        })
                .then(Mono.just(ruleEngineResult));
    }

    private void capRewardToEffectiveAmount(RewardTransactionDTO ruleEngineResult, Reward reward, String initiativeId) {
        if(reward.getAccruedRewardCents().compareTo(ruleEngineResult.getEffectiveAmountCents() )> 0){
            log.warn("[REWARD] The following initiative calculated a reward greater than the amount: initiativeId={}, amount={}, reward={}, trxId={}",
                    initiativeId, ruleEngineResult.getEffectiveAmountCents(), reward.getAccruedRewardCents(), ruleEngineResult.getId());

            reward.setAccruedRewardCents(ruleEngineResult.getEffectiveAmountCents());
        }
    }

    private void applyTransactionCaps(Reward reward, InitiativeConfig initiativeConfig, RewardTransactionDTO trx, Long previousRewards) {
        Long productTypeCapCents = resolveResidualTransactionCap(resolveProductTypeCapCents(trx, initiativeConfig), previousRewards);
        Long voucherAmountCents = resolveResidualTransactionCap(trx.getVoucherAmountCents(), previousRewards);

        long maxApplicableRewardCents = reward.getAccruedRewardCents();
        maxApplicableRewardCents = minIfPresent(maxApplicableRewardCents, productTypeCapCents);
        maxApplicableRewardCents = minIfPresent(maxApplicableRewardCents, voucherAmountCents);

        applyRewardCap(reward, maxApplicableRewardCents);
    }

    private void evaluateInitiativeBudget(Reward reward, UserInitiativeCounters initiativeCounter) {
        Long initiativeBudgetCents = initiativeCounter.getBeneficiaryBudgetCents();
        long totalRewardCents = initiativeCounter.getTotalRewardCents();

        Long remainingBudgetCents = resolveRemainingInitiativeBudgetCents(initiativeBudgetCents, totalRewardCents);
        if (remainingBudgetCents != null) {
            applyRewardCap(reward, remainingBudgetCents);
        }

        updateExhaustedBudget(initiativeCounter, initiativeBudgetCents, totalRewardCents, reward.getAccruedRewardCents());
    }

    private Long resolveResidualTransactionCap(Long capCents, Long previousRewards) {
        if (capCents == null) {
            return null;
        }
        if (previousRewards == null || previousRewards <= 0L) {
            return capCents;
        }
        if (previousRewards >= capCents) {
            return 0L;
        }
        return Math.subtractExact(capCents, previousRewards);
    }

    private long minIfPresent(long amountCents, Long capCents) {
        return capCents != null ? Math.min(amountCents, capCents) : amountCents;
    }

    private Long resolveRemainingInitiativeBudgetCents(Long initiativeBudgetCents, long totalRewardCents) {
        return initiativeBudgetCents != null
                ? Math.max(0L, Math.subtractExact(initiativeBudgetCents, totalRewardCents))
                : null;
    }

    private void applyRewardCap(Reward reward, long maxApplicableRewardCents) {
        if (maxApplicableRewardCents < reward.getAccruedRewardCents()) {
            reward.setCapped(true);
            reward.setAccruedRewardCents(maxApplicableRewardCents);
        }
    }

    private void updateExhaustedBudget(UserInitiativeCounters initiativeCounter, Long initiativeBudgetCents,
                                       long totalRewardCents, long accruedRewardCents) {
        initiativeCounter.setExhaustedBudget(initiativeBudgetCents != null &&
                Math.addExact(totalRewardCents, accruedRewardCents) >= initiativeBudgetCents);
    }

        // capped rewards due to reward limit could bright to refund having reward 0, but the total amount would change
    private boolean isRefundedReward(String initiativeId, RewardTransactionDTO ruleEngineResult) {
        return OperationType.REFUND.equals(ruleEngineResult.getOperationTypeTranscoded()) &&
                ruleEngineResult.getRefundInfo() != null &&
                ruleEngineResult.getRefundInfo().getPreviousRewards() != null &&
                ruleEngineResult.getRefundInfo().getPreviousRewards().get(initiativeId) != null;
    }

    private boolean isRewardedInitiative(Reward initiativeReward) {
        return initiativeReward != null && initiativeReward.getAccruedRewardCents().compareTo(0L) != 0;
    }

    private boolean isJustTrxCountRejection(RewardTransactionDTO ruleEngineResult, String initiativeId) {
        return isJustTrxCountRejection(ruleEngineResult.getInitiativeRejectionReasons().get(initiativeId));
    }

    private boolean isJustTrxCountRejection(List<String> ruleEngineResult) {
        return justTrxCountRejectionReason.equals(ruleEngineResult);
    }

    private void updateCounters(Counters counters, OperationType operationType, Reward reward, Long previousRewards, Long amountCents, Long effectiveAmount, boolean justTrxCountRejection) {
        if(justTrxCountRejection){
            handleTrxCountRejection(counters, operationType, effectiveAmount, reward);
        } else {
            if (previousRewards == null) {
                counters.setTrxNumber(counters.getTrxNumber() + 1);
                counters.setTotalAmountCents(counters.getTotalAmountCents() + effectiveAmount);
            } else {
                if (previousRewards.compareTo(0L)>0) {
                    counters.setTotalAmountCents(counters.getTotalAmountCents() - amountCents);
                    // if previous reward was 0, due to CAP, when reverting it, it should not decrease the counters
                    if (Long.compare(0L, previousRewards + reward.getAccruedRewardCents()) == 0) {
                        counters.setTrxNumber(counters.getTrxNumber() - 1);
                        counters.setTotalAmountCents(counters.getTotalAmountCents() - effectiveAmount);
                        reward.setCompleteRefund(true);
                    }
                }
            }
            counters.setTotalRewardCents(counters.getTotalRewardCents() + (reward.getAccruedRewardCents()));
        }
    }

    private static void handleTrxCountRejection(Counters counters, OperationType operationType, Long effectiveAmountCents, Reward reward) {
        // charge op
        if (OperationType.CHARGE.equals(operationType)) {
            counters.setTrxNumber(counters.getTrxNumber() + 1);
        } else {
            // complete refund
            if (0L == effectiveAmountCents) {
                counters.setTrxNumber(counters.getTrxNumber() - 1);
                reward.setCompleteRefund(true);
            }
        }
    }

    private void updateTemporalCounters(UserInitiativeCounters userInitiativeCounters, OperationType operationType, Reward initiativeReward, RewardTransactionDTO ruleEngineResult, Long previousRewardsCents, InitiativeConfig initiativeConfig, boolean justTrxCountRejection) {
        if (initiativeConfig.isDailyThreshold()) {
            updateTemporalCounter(userInitiativeCounters.getDailyCounters(), RewardConstants.dayDateFormatter, ruleEngineResult, operationType, previousRewardsCents, initiativeReward, justTrxCountRejection);
        }
        if (initiativeConfig.isWeeklyThreshold()) {
            updateTemporalCounter(userInitiativeCounters.getWeeklyCounters(), RewardConstants.weekDateFormatter, ruleEngineResult, operationType, previousRewardsCents, initiativeReward, justTrxCountRejection);
        }
        if (initiativeConfig.isMonthlyThreshold()) {
            updateTemporalCounter(userInitiativeCounters.getMonthlyCounters(), RewardConstants.monthDateFormatter, ruleEngineResult, operationType, previousRewardsCents, initiativeReward, justTrxCountRejection);
        }
        if (initiativeConfig.isYearlyThreshold()) {
            updateTemporalCounter(userInitiativeCounters.getYearlyCounters(), RewardConstants.yearDateFormatter, ruleEngineResult, operationType, previousRewardsCents, initiativeReward, justTrxCountRejection);
        }
    }

    private void updateTemporalCounter(Map<String, Counters> periodicalMap, DateTimeFormatter periodicalKeyFormatter, RewardTransactionDTO ruleEngineResult, OperationType operationType, Long previousRewardsCents, Reward initiativeReward, boolean justTrxCountRejection) {
        updateCounters(periodicalMap.computeIfAbsent(periodicalKeyFormatter.format(ruleEngineResult.getTrxChargeDate()), k -> new Counters()), operationType, initiativeReward, previousRewardsCents, ruleEngineResult.getAmountCents(), ruleEngineResult.getEffectiveAmountCents(), justTrxCountRejection);
    }

    private void updateLastTrxCounters(UserInitiativeCounters initiativeCounter, RewardTransactionDTO ruleEngineResult) {
        LocalDateTime expiredTime = LocalDateTime.now(ZoneOffset.UTC).minus(lastTrxExpired);

        //delete transactions expired
        List<LastTrxInfoDTO> listUpdated = initiativeCounter.getLastTrx()
                .stream()
                .filter(trx -> trx.getElaborationDateTime().isAfter(expiredTime))
                .collect(Collectors.toList());

        //add new processed transaction
        listUpdated.add(baseTransactionProcessed2LastTrxInfoDTOMapper.apply(ruleEngineResult));

        initiativeCounter.setLastTrx(listUpdated);
    }

}
