package com.paylink.accounts.support;

import com.paylink.accounts.application.ports.AccountRepository;
import com.paylink.accounts.domain.AccountHolder;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryAccountRepository implements AccountRepository {

  private final Map<UUID, AccountHolder> byId = new ConcurrentHashMap<>();

  @Override
  public void save(AccountHolder account) {
    boolean phoneTaken =
        byId.values().stream()
            .anyMatch(a -> a.getPhone().equals(account.getPhone()) && !a.getId().equals(account.getId()));
    if (phoneTaken) {
      throw new IllegalStateException("unique constraint violated: phone");
    }
    byId.put(account.getId(), account);
  }

  @Override
  public Optional<AccountHolder> findById(UUID id) {
    return Optional.ofNullable(byId.get(id));
  }

  @Override
  public Optional<AccountHolder> findByPhone(String normalisedPhone) {
    return byId.values().stream().filter(a -> a.getPhone().equals(normalisedPhone)).findFirst();
  }

  public int count() {
    return byId.size();
  }
}
