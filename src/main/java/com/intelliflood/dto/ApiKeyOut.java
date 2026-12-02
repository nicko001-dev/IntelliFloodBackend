package com.intelliflood.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ApiKeyOut(@JsonProperty("api_key") String apiKey) {}
