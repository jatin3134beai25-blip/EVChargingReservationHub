package com.ev.charging.model;

import com.ev.charging.exception.InvalidInputException;

public enum ConnectorType {
    CCS2,
    TYPE2,
    CHADEMO,
    GB_T;

    public static ConnectorType fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new InvalidInputException("Connector type cannot be empty.");
        }
        String normalized = raw.trim().toUpperCase().replace("-", "_");
        try {
            return ConnectorType.valueOf(normalized);
        } catch (IllegalArgumentException e) {
            throw new InvalidInputException("Invalid connector type '" + raw + "'. Use CCS2, TYPE2, CHADEMO, or GB_T.");
        }
    }
}
