package com.paylink.accounts.presentation.dto;

public record RegisterAgentRequest(
    String fullName, String phone, String email, String password, String terminalId) {}
