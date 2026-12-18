package com.paylink.accounts.application.ports;

import java.util.function.Supplier;

/** Runs the work in one database transaction; row locks are released when it ends. */
public interface UnitOfWork {

  <T> T execute(Supplier<T> work);
}
