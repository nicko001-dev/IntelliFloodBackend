package com.intelliflood.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record SubscriptionOut(
        Long id,
        @JsonProperty("phone_masked") String phoneMasked,
        ZoneOut zone,
        String token,
        @JsonProperty("already_subscribed") boolean alreadySubscribed
) {}
