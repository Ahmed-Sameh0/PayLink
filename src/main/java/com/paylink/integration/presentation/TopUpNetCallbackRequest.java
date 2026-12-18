package com.paylink.integration.presentation;

/** Incoming webhook payload sent by TopUpNet when a top-up reaches a final status. */
public record TopUpNetCallbackRequest(String eventId, String paymentReference, String status) {}