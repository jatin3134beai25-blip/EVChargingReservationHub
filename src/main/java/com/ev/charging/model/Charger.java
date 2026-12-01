package com.ev.charging.model;

import com.ev.charging.exception.InvalidInputException;

public class Charger {
    private final int chargerId;
    private final int stationId;
    private final ConnectorType connectorType;
    private final double powerKw;
    private final double ratePerHour;

    public Charger(int chargerId, int stationId, ConnectorType connectorType, double powerKw, double ratePerHour) {
        if (chargerId <= 0 || stationId <= 0) {
            throw new InvalidInputException("Charger ID and Station ID must be positive.");
        }
        if (connectorType == null) {
            throw new InvalidInputException("Connector type is required.");
        }
        if (powerKw <= 0 || ratePerHour <= 0) {
            throw new InvalidInputException("Power (kW) and charging rate (INR/hr) must be positive.");
        }
        this.chargerId = chargerId;
        this.stationId = stationId;
        this.connectorType = connectorType;
        this.powerKw = powerKw;
        this.ratePerHour = ratePerHour;
    }

    public int getChargerId() { return chargerId; }
    public int getStationId() { return stationId; }
    public ConnectorType getConnectorType() { return connectorType; }
    public double getPowerKw() { return powerKw; }
    public double getRatePerHour() { return ratePerHour; }

    public double calculateCost(int durationMinutes) {
        if (durationMinutes <= 0) {
            throw new InvalidInputException("Duration must be positive.");
        }
        return (durationMinutes / 60.0) * ratePerHour;
    }

    @Override
    public String toString() {
        return String.format("Charger %d [Station %d] | %s | %.1f kW | Rs. %.2f/hr",
                chargerId, stationId, connectorType, powerKw, ratePerHour);
    }
}
