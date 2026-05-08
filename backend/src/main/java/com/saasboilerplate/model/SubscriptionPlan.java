package com.saasboilerplate.model;

import java.math.BigDecimal;

public enum SubscriptionPlan {
    FREE("Plan Gratuito", BigDecimal.ZERO),
    BASIC("Plan Básico", new BigDecimal("9999")),
    PRO("Plan Pro", new BigDecimal("24999"));

    private final String title;
    private final BigDecimal price;

    SubscriptionPlan(String title, BigDecimal price) {
        this.title = title;
        this.price = price;
    }

    public String getTitle() { return title; }
    public BigDecimal getPrice() { return price; }
}
