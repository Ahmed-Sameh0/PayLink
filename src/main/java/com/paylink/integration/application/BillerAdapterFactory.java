package com.paylink.integration.application;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/** Resolves the matching {@link BillerAdapter} for a biller code (Factory pattern). */
public class BillerAdapterFactory {

  private final Map<String, BillerAdapter> adapters;

  /** Registers adapters keyed by their normalized uppercase biller code. */
  public BillerAdapterFactory(List<BillerAdapter> adapterList) {
    Objects.requireNonNull(adapterList, "adapterList must not be null");
    Map<String, BillerAdapter> map = new LinkedHashMap<>();
    for (BillerAdapter adapter : adapterList) {
      Objects.requireNonNull(adapter, "adapter must not be null");
      String key = normalize(adapter.billerCode());
      if (map.putIfAbsent(key, adapter) != null) {
        throw new IllegalArgumentException("Duplicate adapter registered for biller: " + key);
      }
    }
    this.adapters = Collections.unmodifiableMap(map);
  }

  /** Returns the adapter registered for the given biller code. */
  public BillerAdapter getAdapter(String billerCode) {
    String key = normalize(billerCode);
    BillerAdapter adapter = adapters.get(key);
    if (adapter == null) {
      throw new BillerIntegrationException("Unsupported biller code: " + key);
    }
    return adapter;
  }

  /** Returns all registered adapters in registration order. */
  public Collection<BillerAdapter> allAdapters() {
    return new ArrayList<>(adapters.values());
  }

  private static String normalize(String code) {
    if (code == null || code.isBlank()) {
      throw new IllegalArgumentException("billerCode must not be blank");
    }
    return code.trim().toUpperCase(Locale.ROOT);
  }
}