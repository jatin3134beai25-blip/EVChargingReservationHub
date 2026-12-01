package com.ev.charging.model;

import com.ev.charging.exception.InvalidInputException;

public class ElectricVehicle {
    private final String vehicleNumber;
    private final String ownerName;
    private final String modelName;
    private final ConnectorType supportedConnector;
    private final double batteryCapacityKwh;

    public ElectricVehicle(String vehicleNumber, String ownerName, String modelName,
                           ConnectorType supportedConnector, double batteryCapacityKwh) {
        if (vehicleNumber == null || vehicleNumber.isBlank()) {
            throw new InvalidInputException("Vehicle number cannot be blank.");
        }
        if (ownerName == null || ownerName.isBlank()) {
            throw new InvalidInputException("Owner name cannot be blank.");
        }
        if (modelName == null || modelName.isBlank()) {
            throw new InvalidInputException("Vehicle model cannot be blank.");
        }
        if (supportedConnector == null) {
            throw new InvalidInputException("Supported connector type is required.");
        }
        if (batteryCapacityKwh <= 0) {
            throw new InvalidInputException("Battery capacity must be positive.");
        }
        this.vehicleNumber = vehicleNumber.trim().toUpperCase();
        this.ownerName = ownerName.trim();
        this.modelName = modelName.trim();
        this.supportedConnector = supportedConnector;
        this.batteryCapacityKwh = batteryCapacityKwh;
    }

    public String getVehicleNumber() { return vehicleNumber; }
    public String getOwnerName() { return ownerName; }
    public String getModelName() { return modelName; }
    public ConnectorType getSupportedConnector() { return supportedConnector; }
    public double getBatteryCapacityKwh() { return batteryCapacityKwh; }

    public boolean isCompatibleWith(Charger charger) {
        return charger != null && this.supportedConnector == charger.getConnectorType();
    }

    @Override
    public String toString() {
        return String.format("%s | %s (%s) | Connector: %s | Battery: %.1f kWh",
                vehicleNumber, modelName, ownerName, supportedConnector, batteryCapacityKwh);
    }
}
