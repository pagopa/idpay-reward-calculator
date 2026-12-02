package it.gov.pagopa.reward.dto.wallet;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BeneficiaryCounterRequestDTO {

  private Long beneficiaryBudgetCents;
}
