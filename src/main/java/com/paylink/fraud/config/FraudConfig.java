package com.paylink.fraud.config;

import com.paylink.fraud.application.CheckFraud;
import com.paylink.fraud.application.ports.AccountBlockPort;
import com.paylink.fraud.application.ports.PaymentActivityPort;
import com.paylink.fraud.domain.FraudLimits;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FraudConfig {

    @Bean
    FraudLimits fraudLimits(
            @Value("${paylink.fraud.minimum-single-payment:5.00}") BigDecimal minimum,
            @Value("${paylink.fraud.maximum-single-payment:10000.00}") BigDecimal maximum,
            @Value("${paylink.fraud.basic-daily-limit:5000.00}") BigDecimal basicDaily,
            @Value("${paylink.fraud.verified-daily-limit:30000.00}") BigDecimal verifiedDaily,
            @Value("${paylink.fraud.velocity-max-payments:5}") int velocityCount,
            @Value("${paylink.fraud.velocity-window:PT60S}") Duration velocityWindow,
            @Value("${paylink.fraud.velocity-block-duration:PT10M}") Duration blockDuration,
            @Value("${paylink.fraud.business-zone:Africa/Cairo}") ZoneId businessZone) {
        return new FraudLimits(
                minimum, maximum, basicDaily, verifiedDaily, velocityCount,
                velocityWindow, blockDuration, businessZone);
    }

    @Bean
    CheckFraud checkFraud(
            FraudLimits limits, PaymentActivityPort activity, AccountBlockPort blocks) {
        return CheckFraud.standard(limits, activity, blocks);
    }
}
