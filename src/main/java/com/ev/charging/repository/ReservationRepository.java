package com.ev.charging.repository;

import com.ev.charging.model.*;
import java.util.List;

public interface ReservationRepository {
    void saveStation(ChargingStation station);
    void saveCharger(Charger charger);
    void saveSlot(ChargingSlot slot);
    void saveVehicle(ElectricVehicle vehicle);
    void commitReservation(Reservation reservation, ChargingSlot slot);
    void cancelReservation(Reservation reservation, ChargingSlot slot);

    List<ChargingStation> loadStations();
    List<Charger> loadChargers();
    List<ChargingSlot> loadSlots();
    List<ElectricVehicle> loadVehicles();
    List<Reservation> loadReservations();
}
