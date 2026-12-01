package com.ev.charging.model;

import com.ev.charging.exception.InvalidInputException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ChargingStation {
    private final int stationId;
    private final String stationName;
    private final String location;
    private final List<Integer> chargerIds = new ArrayList<>();

    public ChargingStation(int stationId, String stationName, String location) {
        if (stationId <= 0) {
            throw new InvalidInputException("Station ID must be positive.");
        }
        if (stationName == null || stationName.isBlank()) {
            throw new InvalidInputException("Station name cannot be blank.");
        }
        if (location == null || location.isBlank()) {
            throw new InvalidInputException("Station location cannot be blank.");
        }
        this.stationId = stationId;
        this.stationName = stationName.trim();
        this.location = location.trim();
    }

    public int getStationId() { return stationId; }
    public String getStationName() { return stationName; }
    public String getLocation() { return location; }

    public void addChargerId(int chargerId) {
        if (!chargerIds.contains(chargerId)) {
            chargerIds.add(chargerId);
        }
    }

    public List<Integer> getChargerIds() {
        return Collections.unmodifiableList(chargerIds);
    }

    @Override
    public String toString() {
        return String.format("Station %d | %s (%s) | Chargers: %d",
                stationId, stationName, location, chargerIds.size());
    }
}
