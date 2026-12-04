package it.gov.pagopa.reward.dto.wallet;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BeneficiaryCounterRequestDTO {

  @NotNull
  @PositiveOrZero
  private Long beneficiaryBudgetCents;
  private String familyId;
}
