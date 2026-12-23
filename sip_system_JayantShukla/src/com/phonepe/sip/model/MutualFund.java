package com.phonepe.sip.model;

import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicReference;

public class MutualFund {
    private final String code;
    private final String name;
    private final String category;
    private final AtomicReference<BigDecimal> currentNav;

    public MutualFund(String code, String name, String category, BigDecimal initialNav) {
        this.code = requireNonBlank(code, "code");
        this.name = requireNonBlank(name, "name");
        this.category = requireNonBlank(category, "category");
        validatePositive(initialNav, "initialNav");
        this.currentNav = new AtomicReference<>(initialNav);
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public BigDecimal getCurrentNav() {
        return currentNav.get();
    }

    public void updateNav(BigDecimal newNav) {
        validatePositive(newNav, "newNav");
        currentNav.set(newNav);
    }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }

    private static void validatePositive(BigDecimal value, String field) {
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(field + " must be > 0");
        }
    }
}
