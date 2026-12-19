package com.paylink.accounts.support;

import com.paylink.accounts.application.ports.UnitOfWork;
import java.util.function.Supplier;

/** Runs work directly and releases the store's row locks when the "transaction" ends. */
public class TestUnitOfWork implements UnitOfWork {

  private final InMemoryWalletStore store;

  public TestUnitOfWork(InMemoryWalletStore store) {
    this.store = store;
  }

  @Override
  public <T> T execute(Supplier<T> work) {
    try {
      return work.get();
    } finally {
      store.releaseLocks();
    }
  }
}
