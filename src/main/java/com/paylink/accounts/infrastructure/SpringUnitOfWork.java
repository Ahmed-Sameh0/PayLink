package com.paylink.accounts.infrastructure;

import com.paylink.accounts.application.ports.UnitOfWork;
import java.util.function.Supplier;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** One database transaction per call; row locks taken inside are released at commit/rollback. */
public class SpringUnitOfWork implements UnitOfWork {

  private final TransactionTemplate template;

  public SpringUnitOfWork(PlatformTransactionManager transactionManager) {
    this.template = new TransactionTemplate(transactionManager);
  }

  @Override
  public <T> T execute(Supplier<T> work) {
    return template.execute(status -> work.get());
  }
}
