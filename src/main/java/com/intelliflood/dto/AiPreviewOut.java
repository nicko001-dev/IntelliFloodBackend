package com.intelliflood.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record AiPreviewOut(
        String source,
        String error,
        String habitants,
        @JsonProperty("habitants_length") int habitantsLength,
        @JsonProperty("sms_text") String smsText,
        String onpc
) {}
