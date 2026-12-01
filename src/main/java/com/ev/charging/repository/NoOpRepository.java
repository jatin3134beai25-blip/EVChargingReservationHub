package com.ev.charging.repository;

import com.ev.charging.model.*;
import java.util.Collections;
import java.util.List;

public class NoOpRepository implements ReservationRepository {
    @Override public void saveStation(ChargingStation station) {}
    @Override public void saveCharger(Charger charger) {}
    @Override public void saveSlot(ChargingSlot slot) {}
    @Override public void saveVehicle(ElectricVehicle vehicle) {}
    @Override public void commitReservation(Reservation reservation, ChargingSlot slot) {}
    @Override public void cancelReservation(Reservation reservation, ChargingSlot slot) {}

    @Override public List<ChargingStation> loadStations() { return Collections.emptyList(); }
    @Override public List<Charger> loadChargers() { return Collections.emptyList(); }
    @Override public List<ChargingSlot> loadSlots() { return Collections.emptyList(); }
    @Override public List<ElectricVehicle> loadVehicles() { return Collections.emptyList(); }
    @Override public List<Reservation> loadReservations() { return Collections.emptyList(); }
}
