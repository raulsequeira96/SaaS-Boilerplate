package com.saasboilerplate.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;

public record WebhookNotification(
    Long id,
    @JsonProperty("live_mode") boolean liveMode,
    String type,
    @JsonProperty("date_created") String dateCreated,
    @JsonProperty("user_id") Long userId,
    String action,
    WebhookData data
) {
    public record WebhookData(String id) {}
}
