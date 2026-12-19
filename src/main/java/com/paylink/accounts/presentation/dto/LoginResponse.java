package com.paylink.accounts.presentation.dto;

import java.time.Instant;

public record LoginResponse(
    AccountResponse account, String accessToken, String tokenType, Instant expiresAt) {}
