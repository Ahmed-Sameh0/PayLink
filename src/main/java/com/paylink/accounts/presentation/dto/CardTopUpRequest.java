package com.paylink.accounts.presentation.dto;

import java.math.BigDecimal;

public record CardTopUpRequest(BigDecimal amount, String currency, String cardToken) {}
