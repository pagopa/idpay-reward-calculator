package it.gov.pagopa.reward.exception.custom;

import it.gov.pagopa.common.web.exception.ServiceException;
import it.gov.pagopa.reward.utils.RewardConstants;

public class UserInitiativeCountersNotFoundException extends ServiceException {

    public UserInitiativeCountersNotFoundException(String initiativeId) {
        super(
                RewardConstants.ExceptionCode.USER_COUNTERS_NOT_FOUND,
                String.format(RewardConstants.ExceptionMessage.USER_COUNTERS_NOT_FOUND_MSG, initiativeId)
        );
    }

    public UserInitiativeCountersNotFoundException(String code, String message) {
        super(code, message);
    }
}

