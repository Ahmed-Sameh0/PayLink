package com.paylink.accounts.application.ports;

import com.paylink.accounts.domain.LedgerEntry;
import com.paylink.accounts.domain.LedgerEntryType;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface LedgerRepository {

  /** Newest first. */
  List<LedgerEntry> findHistory(UUID walletId, int limit, int offset);

  boolean existsByWalletIdAndReference(UUID walletId, String reference);

  /** Sum of the (positive) amounts of entries of a type for one payment, across wallets. */
  BigDecimal sumAmountByTypeAndPaymentReference(LedgerEntryType type, String paymentReference);
}
