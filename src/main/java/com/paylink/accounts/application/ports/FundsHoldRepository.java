package com.paylink.accounts.application.ports;

import com.paylink.accounts.domain.FundsHold;
import java.util.Optional;

public interface FundsHoldRepository {

  void save(FundsHold hold);

  Optional<FundsHold> findByPaymentReference(String paymentReference);
}
