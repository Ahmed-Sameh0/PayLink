package com.paylink.accounts.application.ports;

import com.paylink.accounts.domain.AccountHolder;
import java.util.Optional;
import java.util.UUID;

public interface AccountRepository {

  void save(AccountHolder account);

  Optional<AccountHolder> findById(UUID id);

  Optional<AccountHolder> findByPhone(String normalisedPhone);
}
