package com.paylink.catalog.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class Biller {

    private final String code;
    private String name;
    private boolean enabled = true;
    private final List<BillerService> services = new ArrayList<>();

    public Biller(String code, String name) {
        Objects.requireNonNull(code, "code cannot be null");
        Objects.requireNonNull(name, "name cannot be null");
        if (code.isBlank() || name.isBlank()) {
            throw new IllegalArgumentException("code and name cannot be blank");
        }
        this.code = code;
        this.name = name;
    }

    public void rename(String newName) {
        if (newName == null || newName.isBlank()) {
            throw new IllegalArgumentException("name cannot be blank");
        }
        this.name = newName;
    }

    public void addService(BillerService service) {
        if (findService(service.getServiceType()).isPresent()) {
            throw new IllegalArgumentException("Service already exists: " + service.getServiceType());
        }
        services.add(service);
    }

    public Optional<BillerService> findService(String serviceType) {
        return services.stream().filter(s -> s.getServiceType().equals(serviceType)).findFirst();
    }

    /** Disabling affects new payments only. Payments already in progress are not touched (D-6). */
    public void disable() {
        this.enabled = false;
    }

    public void enable() {
        this.enabled = true;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public List<BillerService> getServices() {
        return Collections.unmodifiableList(services);
    }
}
