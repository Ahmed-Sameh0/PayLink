package com.paylink.accounts.domain;

/** The two balances a wallet exposes. Each is the sum of the ledger entries in that bucket. */
public enum BalanceBucket {
  AVAILABLE,
  HELD
}
