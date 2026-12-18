package com.paylink.accounts.application;

import com.paylink.accounts.domain.LedgerEntry;
import com.paylink.shared.domain.Money;
import java.util.List;
import java.util.UUID;

/** What a customer sees (US-3): two separate balances and a newest-first history page. */
public record WalletOverview(
    UUID ownerId, String currency, Money available, Money held, List<LedgerEntry> history) {}
