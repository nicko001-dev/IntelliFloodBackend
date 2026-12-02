package com.intelliflood.dto;

import java.util.List;

public record BatchIngestOut(int accepted, List<IngestOut> results) {}
