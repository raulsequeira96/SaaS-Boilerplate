package com.saasboilerplate.dto.request;

import com.saasboilerplate.model.SubscriptionPlan;
import jakarta.validation.constraints.NotNull;

public record CreatePreferenceRequest(
    @NotNull(message = "El plan es requerido")
    SubscriptionPlan plan
) {}
