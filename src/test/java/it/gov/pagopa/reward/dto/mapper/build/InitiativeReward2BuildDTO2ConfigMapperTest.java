package it.gov.pagopa.reward.dto.mapper.build;

import it.gov.pagopa.common.utils.TestUtils;
import it.gov.pagopa.reward.dto.InitiativeConfig;
import it.gov.pagopa.reward.dto.build.InitiativeGeneralDTO;
import it.gov.pagopa.reward.dto.build.InitiativeReward2BuildDTO;
import it.gov.pagopa.reward.dto.rule.trx.InitiativeTrxConditions;
import it.gov.pagopa.reward.dto.rule.trx.RewardLimitsDTO;
import it.gov.pagopa.reward.test.fakers.InitiativeReward2BuildDTOFaker;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.Month;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;

class InitiativeReward2BuildDTO2ConfigMapperTest {
    @Test
    void test() {
        // Given
        InitiativeReward2BuildDTO initiative = InitiativeReward2BuildDTOFaker.mockInstanceWithFrequencyType(
                1,
                RewardLimitsDTO.RewardLimitFrequency.DAILY);

        InitiativeReward2BuildDTO2ConfigMapper initiativeReward2BuildDTO2ConfigMapper = new InitiativeReward2BuildDTO2ConfigMapper();

        // When
        InitiativeConfig result = initiativeReward2BuildDTO2ConfigMapper.apply(initiative);

        // Then
        Assertions.assertNotNull(result);
        Assertions.assertEquals(initiative.getInitiativeId(), result.getInitiativeId());
        Assertions.assertEquals(initiative.getInitiativeName(), result.getInitiativeName());
        Assertions.assertEquals(initiative.getOrganizationId(), result.getOrganizationId());
        Assertions.assertEquals(initiative.getGeneral().getStartDate(), result.getStartDate());
        Assertions.assertEquals(initiative.getGeneral().getEndDate(), result.getEndDate());
        Assertions.assertEquals(initiative.getGeneral().getBeneficiaryBudgetCents(), result.getBeneficiaryBudgetCents());
        Assertions.assertSame(initiative.getTrxRule(), result.getTrxRule());
        Assertions.assertSame(initiative.getRewardRule(), result.getRewardRule());
        Assertions.assertSame(initiative.getInitiativeRewardType(), result.getInitiativeRewardType());
        Assertions.assertEquals(InitiativeReward2BuildDTOFaker.VOUCHER_DURATION_DAYS, result.getVoucherDurationDays());
        Assertions.assertEquals(initiative.getGeneral().getDynamicVoucherEnabled(), result.getDynamicVoucherEnabled());
        Assertions.assertEquals(initiative.getGeneral().getAuthorizationExpirationMinutes(), result.getAuthorizationExpirationMinutes());
        Assertions.assertEquals(initiative.getGeneral().getPdfVoucherTemplate(), result.getPdfVoucherTemplate());
        Assertions.assertEquals(initiative.getGeneral().getPdfLogoURL(), result.getPdfLogoURL());
        Assertions.assertEquals(InitiativeReward2BuildDTOFaker.MAX_TRX, result.getMaxTrx());

        TestUtils.checkNotNullFields(result, "productTypeBudgetCents");

    }

    @Test
    void givenGeneralWithoutVoucherDurationDays_whenApply_thenVoucherDurationDaysIsNull() {
        // Given
        InitiativeReward2BuildDTO initiative = InitiativeReward2BuildDTOFaker.mockInstanceWithFrequencyType(
                1,
                RewardLimitsDTO.RewardLimitFrequency.DAILY);
        initiative.getGeneral().setVoucherDurationDays(null);

        InitiativeReward2BuildDTO2ConfigMapper initiativeReward2BuildDTO2ConfigMapper = new InitiativeReward2BuildDTO2ConfigMapper();

        // When
        InitiativeConfig result = initiativeReward2BuildDTO2ConfigMapper.apply(initiative);

        // Then
        Assertions.assertNotNull(result);
        Assertions.assertNull(result.getVoucherDurationDays());
        TestUtils.checkNotNullFields(result, "productTypeBudgetCents", "voucherDurationDays");
    }

    @Test
    void givenLegacyMessageWithoutVoucherDurationDays_whenDeserializeAndApply_thenVoucherDurationDaysIsNull() {
        // Given
        String legacyPayload = """
                {"initiativeId":"INITIATIVE_ID","initiativeName":"NAME","organizationId":"ORGANIZATION_ID",
                 "general":{"beneficiaryType":"PF","beneficiaryBudgetCents":10000,"startDate":"2026-01-01","endDate":"2026-12-31"},
                 "trxRule":{}}
                """;

        // When
        InitiativeReward2BuildDTO initiative = TestUtils.objectMapper.readValue(legacyPayload, InitiativeReward2BuildDTO.class);
        InitiativeConfig result = new InitiativeReward2BuildDTO2ConfigMapper().apply(initiative);

        // Then
        Assertions.assertNull(initiative.getGeneral().getVoucherDurationDays());
        Assertions.assertNull(result.getVoucherDurationDays());
        Assertions.assertNull(result.getDynamicVoucherEnabled());
        Assertions.assertNull(result.getAuthorizationExpirationMinutes());
        Assertions.assertEquals(10000L, result.getBeneficiaryBudgetCents());
        Assertions.assertEquals(LocalDate.of(2026, Month.DECEMBER, 31), result.getEndDate());
    }

    @Test
    void givenMessageWithVoucherConfiguration_whenDeserializeAndApply_thenVoucherConfigurationIsMapped() {
        // Given
        String payload = """
                {"initiativeId":"INITIATIVE_ID","initiativeName":"NAME","organizationId":"ORGANIZATION_ID",
                 "general":{"beneficiaryType":"PF","beneficiaryBudgetCents":10000,"voucherDurationDays":30,
                            "dynamicVoucherEnabled":true,"authorizationExpirationMinutes":15},
                 "trxRule":{}}
                """;

        // When
        InitiativeReward2BuildDTO initiative = TestUtils.objectMapper.readValue(payload, InitiativeReward2BuildDTO.class);
        InitiativeConfig result = new InitiativeReward2BuildDTO2ConfigMapper().apply(initiative);

        // Then
        Assertions.assertEquals(30, initiative.getGeneral().getVoucherDurationDays());
        Assertions.assertEquals(30, result.getVoucherDurationDays());
        Assertions.assertEquals(true, result.getDynamicVoucherEnabled());
        Assertions.assertEquals(15, result.getAuthorizationExpirationMinutes());
        Assertions.assertNull(result.getMaxTrx());
    }

    @Test
    void givenMessageWithMaxTrx_whenDeserializeAndApply_thenMaxTrxIsMapped() {
        // Given
        String payload = """
                {"initiativeId":"INITIATIVE_ID","initiativeName":"NAME","organizationId":"ORGANIZATION_ID",
                 "general":{"beneficiaryType":"PF","beneficiaryBudgetCents":10000,"maxTrx":1},
                 "trxRule":{}}
                """;

        // When
        InitiativeReward2BuildDTO initiative = TestUtils.objectMapper.readValue(payload, InitiativeReward2BuildDTO.class);
        InitiativeConfig result = new InitiativeReward2BuildDTO2ConfigMapper().apply(initiative);

        // Then
        Assertions.assertEquals(1L, result.getMaxTrx());
    }

    @Test
    void mapperDailyFrequencyType() {
        // Given
        InitiativeReward2BuildDTO initiative = InitiativeReward2BuildDTOFaker.mockInstanceWithFrequencyType(
                1,
                RewardLimitsDTO.RewardLimitFrequency.DAILY);

        InitiativeReward2BuildDTO2ConfigMapper initiativeReward2BuildDTO2ConfigMapper = new InitiativeReward2BuildDTO2ConfigMapper();

        // When
        InitiativeConfig result = initiativeReward2BuildDTO2ConfigMapper.apply(initiative);

        // Then
        Assertions.assertNotNull(result);
        TestUtils.checkNotNullFields(result, "productTypeBudgetCents");
        Assertions.assertTrue(result.isDailyThreshold());
        Assertions.assertFalse(result.isWeeklyThreshold());
        Assertions.assertFalse(result.isMonthlyThreshold());
        Assertions.assertFalse(result.isYearlyThreshold());


        TestUtils.checkNotNullFields(result, "productTypeBudgetCents");
    }

    @Test
    void mapperWeeklyFrequencyType() {
        // Given
        InitiativeReward2BuildDTO initiative = InitiativeReward2BuildDTOFaker.mockInstanceWithFrequencyType(
                1,
                RewardLimitsDTO.RewardLimitFrequency.WEEKLY);

        InitiativeReward2BuildDTO2ConfigMapper initiativeReward2BuildDTO2ConfigMapper = new InitiativeReward2BuildDTO2ConfigMapper();

        // When
        InitiativeConfig result = initiativeReward2BuildDTO2ConfigMapper.apply(initiative);

        // Then
        Assertions.assertNotNull(result);
        TestUtils.checkNotNullFields(result, "productTypeBudgetCents");
        Assertions.assertFalse(result.isDailyThreshold());
        Assertions.assertTrue(result.isWeeklyThreshold());
        Assertions.assertFalse(result.isMonthlyThreshold());
        Assertions.assertFalse(result.isYearlyThreshold());

    }

    @Test
    void mapperMonthlyFrequencyType() {
        // Given
        InitiativeReward2BuildDTO initiative = InitiativeReward2BuildDTOFaker.mockInstanceWithFrequencyType(
                1,
                RewardLimitsDTO.RewardLimitFrequency.MONTHLY);

        InitiativeReward2BuildDTO2ConfigMapper initiativeReward2BuildDTO2ConfigMapper = new InitiativeReward2BuildDTO2ConfigMapper();

        // When
        InitiativeConfig result = initiativeReward2BuildDTO2ConfigMapper.apply(initiative);

        // Then
        Assertions.assertNotNull(result);
        TestUtils.checkNotNullFields(result, "productTypeBudgetCents");
        Assertions.assertFalse(result.isDailyThreshold());
        Assertions.assertFalse(result.isWeeklyThreshold());
        Assertions.assertTrue(result.isMonthlyThreshold());
        Assertions.assertFalse(result.isYearlyThreshold());

    }

    @Test
    void mapperYearlyFrequencyType() {
        // Given
        InitiativeReward2BuildDTO initiative = InitiativeReward2BuildDTOFaker.mockInstanceWithFrequencyType(
                1,
                RewardLimitsDTO.RewardLimitFrequency.YEARLY);

        InitiativeReward2BuildDTO2ConfigMapper initiativeReward2BuildDTO2ConfigMapper = new InitiativeReward2BuildDTO2ConfigMapper();

        // When
        InitiativeConfig result = initiativeReward2BuildDTO2ConfigMapper.apply(initiative);

        // Then
        Assertions.assertNotNull(result);
        TestUtils.checkNotNullFields(result, "productTypeBudgetCents");
        Assertions.assertFalse(result.isDailyThreshold());
        Assertions.assertFalse(result.isWeeklyThreshold());
        Assertions.assertFalse(result.isMonthlyThreshold());
        Assertions.assertTrue(result.isYearlyThreshold());

    }

    @Test
    void mapperAllFrequencyType() {
        // Given
        InitiativeReward2BuildDTO initiative = InitiativeReward2BuildDTOFaker.mockInstance(1);
        initiative.getGeneral().setStartDate(LocalDate.MIN);
        initiative.getGeneral().setEndDate(LocalDate.MAX);
        initiative.getTrxRule().setRewardLimits(List.of(
                RewardLimitsDTO.builder().frequency(RewardLimitsDTO.RewardLimitFrequency.DAILY).build(),
                RewardLimitsDTO.builder().frequency(RewardLimitsDTO.RewardLimitFrequency.WEEKLY).build(),
                RewardLimitsDTO.builder().frequency(RewardLimitsDTO.RewardLimitFrequency.MONTHLY).build(),
                RewardLimitsDTO.builder().frequency(RewardLimitsDTO.RewardLimitFrequency.YEARLY).build()
        ));

        InitiativeReward2BuildDTO2ConfigMapper initiativeReward2BuildDTO2ConfigMapper = new InitiativeReward2BuildDTO2ConfigMapper();

        // When
        InitiativeConfig result = initiativeReward2BuildDTO2ConfigMapper.apply(initiative);

        // Then
        Assertions.assertNotNull(result);
        TestUtils.checkNotNullFields(result, "productTypeBudgetCents");
        Assertions.assertTrue(result.isDailyThreshold());
        Assertions.assertTrue(result.isWeeklyThreshold());
        Assertions.assertTrue(result.isMonthlyThreshold());
        Assertions.assertTrue(result.isYearlyThreshold());

    }

    @Test
    void mapperIllegalFrequencyTypeNull() {
        // Given
        InitiativeReward2BuildDTO initiative = new InitiativeReward2BuildDTO();
        initiative.setInitiativeId("INITIATIVE_ID");

        InitiativeGeneralDTO initiativeGeneralDTO = new InitiativeGeneralDTO();
        initiative.setGeneral(initiativeGeneralDTO);

        initiative.setTrxRule(new InitiativeTrxConditions());

        initiative.getTrxRule().setRewardLimits(List.of(
                RewardLimitsDTO.builder().frequency(null)
                        .rewardLimitCents(100_00L).build()
        ));

        InitiativeReward2BuildDTO2ConfigMapper initiativeReward2BuildDTO2ConfigMapper = new InitiativeReward2BuildDTO2ConfigMapper();

        // When
        IllegalArgumentException actualException = assertThrows(
                IllegalArgumentException.class,
                () -> initiativeReward2BuildDTO2ConfigMapper.apply(initiative));

        // Then
        Assertions.assertEquals("Frequency cannot be null", actualException.getMessage());
    }

    @Test
    void mapper_whenPdfVoucherTemplateNull() {
        // Given
        InitiativeReward2BuildDTO initiative = InitiativeReward2BuildDTOFaker.mockInstanceWithFrequencyType(
                1,
                RewardLimitsDTO.RewardLimitFrequency.DAILY);

        InitiativeGeneralDTO general = initiative.getGeneral();
        general.setPdfVoucherTemplate(null);

        InitiativeReward2BuildDTO2ConfigMapper initiativeReward2BuildDTO2ConfigMapper = new InitiativeReward2BuildDTO2ConfigMapper();
        // When
        InitiativeConfig result = initiativeReward2BuildDTO2ConfigMapper.apply(initiative);

        // Then
        Assertions.assertNull(result.getPdfVoucherTemplate());

        TestUtils.checkNotNullFields(result, "productTypeBudgetCents", "pdfVoucherTemplate");

    }

    @Test
    void mapper_whenLogoURLNull() {
        // Given
        InitiativeReward2BuildDTO initiative = InitiativeReward2BuildDTOFaker.mockInstanceWithFrequencyType(
                1,
                RewardLimitsDTO.RewardLimitFrequency.DAILY);

        InitiativeGeneralDTO general = initiative.getGeneral();
        general.setPdfLogoURL(null);

        InitiativeReward2BuildDTO2ConfigMapper initiativeReward2BuildDTO2ConfigMapper = new InitiativeReward2BuildDTO2ConfigMapper();


        // When
        InitiativeConfig result = initiativeReward2BuildDTO2ConfigMapper.apply(initiative);

        // Then
        Assertions.assertNull(result.getPdfLogoURL());

        TestUtils.checkNotNullFields(result, "productTypeBudgetCents", "pdfLogoURL");

    }
}
