package com.paylink.accounts.infrastructure.persistence.entity;

import com.paylink.accounts.domain.AccountBlock;
import com.paylink.accounts.domain.AccountHolder;
import com.paylink.accounts.domain.AccountRole;
import com.paylink.accounts.domain.VerificationLevel;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Table "users" (as in the ERD). Blocks live in account_blocks instead of two columns. */
@Entity
@Table(name = "users")
public class AccountEntity {

  @Id
  @Column(name = "user_id", nullable = false)
  private UUID id;

  @Column(name = "full_name", nullable = false, length = 120)
  private String fullName;

  @Column(name = "phone_number", nullable = false, length = 20, unique = true)
  private String phone;

  @Column(length = 150)
  private String email;

  @Column(name = "password_hash", nullable = false, length = 255)
  private String passwordHash;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private AccountRole role;

  @Enumerated(EnumType.STRING)
  @Column(name = "verification_level", nullable = false, length = 20)
  private VerificationLevel verificationLevel;

  @Column(name = "terminal_id", length = 50)
  private String terminalId;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @OneToMany(mappedBy = "account", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<AccountBlockEntity> blocks = new ArrayList<>();

  protected AccountEntity() {}

  public static AccountEntity fromDomain(AccountHolder holder) {
    AccountEntity e = new AccountEntity();
    e.id = holder.getId();
    e.fullName = holder.getFullName();
    e.phone = holder.getPhone();
    e.email = holder.getEmail();
    e.passwordHash = holder.getPasswordHash();
    e.role = holder.getRole();
    e.terminalId = holder.getTerminalId();
    e.createdAt = holder.getCreatedAt();
    e.updateFromDomain(holder);
    return e;
  }

  /** Only the verification level and the block history can change after registration. */
  public void updateFromDomain(AccountHolder holder) {
    this.verificationLevel = holder.getVerificationLevel();
    Map<UUID, AccountBlockEntity> existing = new HashMap<>();
    for (AccountBlockEntity b : blocks) {
      existing.put(b.getId(), b);
    }
    for (AccountBlock block : holder.getBlocks()) {
      AccountBlockEntity entity = existing.get(block.getId());
      if (entity == null) {
        blocks.add(AccountBlockEntity.fromDomain(block, this));
      } else {
        entity.syncFrom(block);
      }
    }
  }

  public AccountHolder toDomain() {
    List<AccountBlock> domainBlocks = new ArrayList<>();
    for (AccountBlockEntity b : blocks) {
      domainBlocks.add(b.toDomain());
    }
    return AccountHolder.reconstitute(id, fullName, phone, email, passwordHash, role,
        verificationLevel, terminalId, createdAt, domainBlocks);
  }
}
