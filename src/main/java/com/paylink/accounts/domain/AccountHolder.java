package com.paylink.accounts.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * A person or organisation that can log in: customer, agent, admin or support employee. Customers
 * carry a verification level; agents carry a terminal id; every account keeps its block history.
 */
public class AccountHolder {

  private static final Pattern PHONE = Pattern.compile("^\\+?\\d{10,15}$");

  private final UUID id;
  private final String fullName;
  private final String phone;
  private final String email;
  private final String passwordHash;
  private final AccountRole role;
  private VerificationLevel verificationLevel;
  private final String terminalId;
  private final Instant createdAt;
  private final List<AccountBlock> blocks = new ArrayList<>();

  private AccountHolder(
      UUID id,
      String fullName,
      String phone,
      String email,
      String passwordHash,
      AccountRole role,
      VerificationLevel verificationLevel,
      String terminalId,
      Instant createdAt) {
    this.id = Objects.requireNonNull(id);
    this.fullName = requireText(fullName, "fullName");
    this.phone = normalisePhone(phone);
    this.email = email;
    this.passwordHash = requireText(passwordHash, "passwordHash");
    this.role = Objects.requireNonNull(role, "role cannot be null");
    this.verificationLevel = Objects.requireNonNull(verificationLevel);
    this.terminalId = terminalId;
    this.createdAt = Objects.requireNonNull(createdAt);
  }

  public static AccountHolder registerCustomer(
      String fullName, String phone, String email, String passwordHash) {
    return new AccountHolder(UUID.randomUUID(), fullName, phone, email, passwordHash,
        AccountRole.CUSTOMER, VerificationLevel.BASIC, null, Instant.now());
  }

  public static AccountHolder registerAgent(
      String fullName, String phone, String email, String passwordHash, String terminalId) {
    requireText(terminalId, "terminalId");
    return new AccountHolder(UUID.randomUUID(), fullName, phone, email, passwordHash,
        AccountRole.AGENT, VerificationLevel.BASIC, terminalId, Instant.now());
  }

  public static AccountHolder registerStaff(
      AccountRole role, String fullName, String phone, String email, String passwordHash) {
    if (role != AccountRole.ADMIN && role != AccountRole.SUPPORT) {
      throw new IllegalArgumentException("staff role must be ADMIN or SUPPORT");
    }
    return new AccountHolder(UUID.randomUUID(), fullName, phone, email, passwordHash, role,
        VerificationLevel.BASIC, null, Instant.now());
  }

  public static AccountHolder reconstitute(
      UUID id,
      String fullName,
      String phone,
      String email,
      String passwordHash,
      AccountRole role,
      VerificationLevel verificationLevel,
      String terminalId,
      Instant createdAt,
      List<AccountBlock> blocks) {
    AccountHolder holder = new AccountHolder(id, fullName, phone, email, passwordHash, role,
        verificationLevel, terminalId, createdAt);
    holder.blocks.addAll(blocks);
    return holder;
  }

  public void upgradeToVerified() {
    if (role != AccountRole.CUSTOMER) {
      throw new IllegalStateException("Only customers have a verification level to upgrade");
    }
    if (verificationLevel == VerificationLevel.VERIFIED) {
      throw new IllegalStateException("Customer is already verified");
    }
    this.verificationLevel = VerificationLevel.VERIFIED;
  }

  /** Blocks the account. {@code until} is null for a block that only support can lift. */
  public void block(BlockSource source, String reason, Instant now, Instant until) {
    AccountBlock block = new AccountBlock(source, reason, now, until);
    boolean sameSourceAlreadyActive =
        blocks.stream().anyMatch(b -> b.getSource() == source && b.isActiveAt(now));
    if (!sameSourceAlreadyActive) {
      blocks.add(block);
    }
  }

  /** Lifts every active block, including velocity blocks. */
  public void unblock(Instant now) {
    List<AccountBlock> active = blocks.stream().filter(b -> b.isActiveAt(now)).toList();
    if (active.isEmpty()) {
      throw new IllegalStateException("Account is not blocked");
    }
    active.forEach(b -> b.lift(now));
  }

  public boolean isBlocked(Instant now) {
    return blocks.stream().anyMatch(b -> b.isActiveAt(now));
  }

  private static String requireText(String value, String name) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(name + " cannot be blank");
    }
    return value.trim();
  }

  private static String normalisePhone(String raw) {
    String cleaned = requireText(raw, "phone").replaceAll("[\\s\\-()]", "");
    if (!PHONE.matcher(cleaned).matches()) {
      throw new IllegalArgumentException("phone number is not valid: " + raw);
    }
    return cleaned;
  }

  public UUID getId() {
    return id;
  }

  public String getFullName() {
    return fullName;
  }

  public String getPhone() {
    return phone;
  }

  public String getEmail() {
    return email;
  }

  public String getPasswordHash() {
    return passwordHash;
  }

  public AccountRole getRole() {
    return role;
  }

  public VerificationLevel getVerificationLevel() {
    return verificationLevel;
  }

  public String getTerminalId() {
    return terminalId;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public List<AccountBlock> getBlocks() {
    return Collections.unmodifiableList(blocks);
  }
}
