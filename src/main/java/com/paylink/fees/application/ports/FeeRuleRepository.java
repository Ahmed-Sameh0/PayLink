package com.paylink.fees.application.ports;

import java.util.Optional;

import com.paylink.fees.domain.FeeRuleDefinition;

public interface FeeRuleRepository {

    Optional<FeeRuleDefinition> findByBillerCode(String billerCode);
}
