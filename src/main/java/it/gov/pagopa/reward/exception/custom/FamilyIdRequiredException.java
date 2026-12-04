package it.gov.pagopa.reward.exception.custom;

import it.gov.pagopa.common.web.exception.ServiceException;
import it.gov.pagopa.reward.utils.RewardConstants;

public class FamilyIdRequiredException extends ServiceException {

    public FamilyIdRequiredException(String initiativeId) {
        super(
                RewardConstants.ExceptionCode.FAMILY_ID_REQUIRED,
                String.format(RewardConstants.ExceptionMessage.FAMILY_ID_REQUIRED_MSG, initiativeId)
        );
    }

    public FamilyIdRequiredException(String code, String message) {
        super(code, message);
    }
}



