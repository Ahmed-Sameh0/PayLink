package com.paylink.fraud.application.ports;

import com.paylink.shared.domain.VerificationLevel;

public interface AccountVerificationPort {

    VerificationLevel verificationLevel(String accountId);
}
