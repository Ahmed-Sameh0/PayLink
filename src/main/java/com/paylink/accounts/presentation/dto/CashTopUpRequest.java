package com.paylink.accounts.presentation.dto;

import java.math.BigDecimal;

public record CashTopUpRequest(BigDecimal amount, String currency) {}
