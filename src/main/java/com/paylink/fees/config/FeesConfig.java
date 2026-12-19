package com.paylink.fees.config;

import com.paylink.fees.application.CalculateCommission;
import com.paylink.fees.application.CalculateFee;
import com.paylink.fees.application.ports.FeeRuleRepository;
import com.paylink.fees.application.ports.PromotionRepository;
import java.math.BigDecimal;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FeesConfig {

    @Bean
    CalculateFee calculateFee(
            FeeRuleRepository feeRules, PromotionRepository promotions, Clock clock) {
        return new CalculateFee(feeRules, promotions, clock);
    }

    @Bean
    CalculateCommission calculateCommission(
            @Value("${paylink.fees.commission-rate:0.40}") BigDecimal commissionRate) {
        return new CalculateCommission(commissionRate);
    }
}
