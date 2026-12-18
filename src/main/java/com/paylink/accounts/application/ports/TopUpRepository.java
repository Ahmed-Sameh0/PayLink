package com.paylink.accounts.application.ports;

import com.paylink.accounts.domain.WalletTopUp;

public interface TopUpRepository {

  void save(WalletTopUp topUp);
}
