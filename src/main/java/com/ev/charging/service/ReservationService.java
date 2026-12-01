package com.ev.charging.service;

import com.ev.charging.exception.InvalidInputException;
import com.ev.charging.exception.ReservationException;
import com.ev.charging.model.*;
import com.ev.charging.repository.ReservationRepository;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public class ReservationService {
    private final ReservationRepository repository;
    private final Map<Integer, ChargingStation> stations = new LinkedHashMap<>();
    private final Map<Integer, Charger> chargers = new LinkedHashMap<>();
    private final Map<Integer, ChargingSlot> slots = new LinkedHashMap<>();
    private final Map<String, ElectricVehicle> vehicles = new LinkedHashMap<>();
    private final Map<Integer, Reservation> reservations = new LinkedHashMap<>();
    private final AtomicInteger reservationSeq = new AtomicInteger(1);

    public ReservationService(ReservationRepository repository) {
        this.repository = Objects.requireNonNull(repository, "Repository cannot be null");
    }

    public synchronized void loadFromRepository() {
        stations.clear();
        chargers.clear();
        slots.clear();
        vehicles.clear();
        reservations.clear();

        for (ChargingStation s : repository.loadStations()) {
            stations.put(s.getStationId(), s);
        }
        for (Charger ch : repository.loadChargers()) {
            chargers.put(ch.getChargerId(), ch);
            ChargingStation st = stations.get(ch.getStationId());
            if (st != null) {
                st.addChargerId(ch.getChargerId());
            }
        }
        for (ChargingSlot sl : repository.loadSlots()) {
            slots.put(sl.getSlotId(), sl);
        }
        for (ElectricVehicle v : repository.loadVehicles()) {
            vehicles.put(v.getVehicleNumber(), v);
        }
        int maxResId = 0;
        for (Reservation r : repository.loadReservations()) {
            reservations.put(r.getReservationId(), r);
            if (r.getReservationId() > maxResId) {
                maxResId = r.getReservationId();
            }
        }
        reservationSeq.set(maxResId + 1);
    }

    public synchronized ChargingStation addStation(int stationId, String name, String location) throws ReservationException {
        if (stations.containsKey(stationId)) {
            throw new ReservationException("Station ID " + stationId + " already exists.");
        }
        ChargingStation station = new ChargingStation(stationId, name, location);
        repository.saveStation(station);
        stations.put(stationId, station);
        return station;
    }

    public synchronized Charger addCharger(int chargerId, int stationId, ConnectorType connectorType,
                                           double powerKw, double ratePerHour) throws ReservationException {
        ChargingStation station = stations.get(stationId);
        if (station == null) {
            throw new ReservationException("Station ID " + stationId + " does not exist.");
        }
        if (chargers.containsKey(chargerId)) {
            throw new ReservationException("Charger ID " + chargerId + " already exists.");
        }
        Charger charger = new Charger(chargerId, stationId, connectorType, powerKw, ratePerHour);
        repository.saveCharger(charger);
        chargers.put(chargerId, charger);
        station.addChargerId(chargerId);
        return charger;
    }

    public synchronized ChargingSlot addChargingSlot(int slotId, int chargerId, LocalDate date,
                                                     LocalTime startTime, LocalTime endTime) throws ReservationException {
        if (!chargers.containsKey(chargerId)) {
            throw new ReservationException("Charger ID " + chargerId + " does not exist.");
        }
        if (slots.containsKey(slotId)) {
            throw new ReservationException("Slot ID " + slotId + " already exists.");
        }
        for (ChargingSlot existing : slots.values()) {
            if (existing.overlaps(chargerId, date, startTime, endTime)) {
                throw new ReservationException("Slot overlaps with existing Slot " + existing.getSlotId() +
                        " (" + existing.getStartTime() + "-" + existing.getEndTime() + ") on Charger " + chargerId);
            }
        }
        ChargingSlot slot = new ChargingSlot(slotId, chargerId, date, startTime, endTime, false);
        repository.saveSlot(slot);
        slots.put(slotId, slot);
        return slot;
    }

    public synchronized ElectricVehicle registerVehicle(String vehicleNumber, String ownerName, String modelName,
                                                       ConnectorType connectorType, double batteryCapacityKwh) throws ReservationException {
        String key = vehicleNumber == null ? "" : vehicleNumber.trim().toUpperCase();
        if (vehicles.containsKey(key)) {
            throw new ReservationException("Vehicle " + key + " is already registered.");
        }
        ElectricVehicle ev = new ElectricVehicle(key, ownerName, modelName, connectorType, batteryCapacityKwh);
        repository.saveVehicle(ev);
        vehicles.put(ev.getVehicleNumber(), ev);
        return ev;
    }

    public synchronized List<ChargingSlot> findCompatibleAvailableSlots(String vehicleNumber, int stationId, LocalDate date)
            throws ReservationException {
        ElectricVehicle ev = getVehicleOrThrow(vehicleNumber);
        if (!stations.containsKey(stationId)) {
            throw new ReservationException("Station ID " + stationId + " not found.");
        }
        return slots.values().stream()
                .filter(sl -> !sl.isBooked())
                .filter(sl -> sl.getDate().equals(date))
                .filter(sl -> {
                    Charger ch = chargers.get(sl.getChargerId());
                    return ch != null && ch.getStationId() == stationId && ev.isCompatibleWith(ch);
                })
                .sorted(Comparator.comparing(ChargingSlot::getStartTime).thenComparingInt(ChargingSlot::getSlotId))
                .collect(Collectors.toList());
    }

    public synchronized Reservation reserveSpecificSlot(String vehicleNumber, int slotId) throws ReservationException {
        ElectricVehicle ev = getVehicleOrThrow(vehicleNumber);
        ChargingSlot slot = slots.get(slotId);
        if (slot == null) {
            throw new ReservationException("Charging slot " + slotId + " not found.");
        }
        if (slot.isBooked()) {
            throw new ReservationException("Slot " + slotId + " is already booked.");
        }
        Charger charger = chargers.get(slot.getChargerId());
        if (charger == null || !ev.isCompatibleWith(charger)) {
            throw new ReservationException("Connector mismatch: Vehicle " + ev.getVehicleNumber() +
                    " requires " + ev.getSupportedConnector() + ", but Charger " + slot.getChargerId() +
                    " provides " + (charger == null ? "UNKNOWN" : charger.getConnectorType()));
        }

        // Prevent overlapping active reservations on the same charger & date or same vehicle & date
        for (Reservation existing : reservations.values()) {
            if (existing.overlaps(charger.getChargerId(), slot.getDate(), slot.getStartTime(), slot.getEndTime())) {
                throw new ReservationException("Overlapping reservation exists on Charger " + charger.getChargerId());
            }
            if (existing.getStatus() != ReservationStatus.CANCELLED
                    && existing.getVehicleNumber().equals(ev.getVehicleNumber())
                    && existing.getDate().equals(slot.getDate())
                    && existing.getStartTime().isBefore(slot.getEndTime())
                    && slot.getStartTime().isBefore(existing.getEndTime())) {
                throw new ReservationException("Vehicle " + ev.getVehicleNumber() + " already has an overlapping booking.");
            }
        }

        int duration = slot.getDurationMinutes();
        double cost = charger.calculateCost(duration);
        int resId = reservationSeq.getAndIncrement();

        Reservation reservation = new Reservation(
                resId, ev.getVehicleNumber(), charger.getStationId(), charger.getChargerId(),
                slot.getSlotId(), slot.getDate(), slot.getStartTime(), slot.getEndTime(),
                duration, cost, ReservationStatus.CONFIRMED, LocalDateTime.now());

        slot.setBooked(true);
        repository.commitReservation(reservation, slot);
        reservations.put(resId, reservation);
        return reservation;
    }

    public synchronized Reservation autoReserveBestSlot(String vehicleNumber, int stationId, LocalDate date)
            throws ReservationException {
        List<ChargingSlot> candidates = findCompatibleAvailableSlots(vehicleNumber, stationId, date);
        if (candidates.isEmpty()) {
            throw new ReservationException("No compatible available slots at Station " + stationId + " on " + date);
        }
        return reserveSpecificSlot(vehicleNumber, candidates.get(0).getSlotId());
    }

    public synchronized void cancelReservation(int reservationId) throws ReservationException {
        Reservation res = reservations.get(reservationId);
        if (res == null) {
            throw new ReservationException("Reservation #" + reservationId + " not found.");
        }
        if (res.getStatus() == ReservationStatus.CANCELLED) {
            throw new ReservationException("Reservation #" + reservationId + " is already cancelled.");
        }
        ChargingSlot slot = slots.get(res.getSlotId());
        res.setStatus(ReservationStatus.CANCELLED);
        if (slot != null) {
            slot.setBooked(false);
            repository.cancelReservation(res, slot);
        }
    }

    public synchronized int importVehiclesFromCsv(String csvPath) throws ReservationException {
        int count = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(csvPath))) {
            String line;
            boolean header = true;
            while ((line = br.readLine()) != null) {
                if (header) { header = false; continue; }
                if (line.isBlank()) continue;
                String[] parts = line.split(",");
                if (parts.length < 5) {
                    throw new InvalidInputException("Invalid CSV row: " + line);
                }
                String vehNo = parts[0].trim().toUpperCase();
                if (!vehicles.containsKey(vehNo)) {
                    registerVehicle(vehNo, parts[1].trim(), parts[2].trim(),
                            ConnectorType.fromString(parts[3].trim()), Double.parseDouble(parts[4].trim()));
                    count++;
                }
            }
        } catch (IOException e) {
            throw new ReservationException("Failed to read CSV file: " + e.getMessage());
        }
        return count;
    }

    private ElectricVehicle getVehicleOrThrow(String vehicleNumber) throws ReservationException {
        if (vehicleNumber == null || vehicleNumber.isBlank()) {
            throw new InvalidInputException("Vehicle number cannot be blank.");
        }
        ElectricVehicle ev = vehicles.get(vehicleNumber.trim().toUpperCase());
        if (ev == null) {
            throw new ReservationException("Vehicle " + vehicleNumber + " is not registered.");
        }
        return ev;
    }

    public synchronized List<ChargingStation> getAllStations() { return new ArrayList<>(stations.values()); }
    public synchronized List<Charger> getAllChargers() { return new ArrayList<>(chargers.values()); }
    public synchronized List<ChargingSlot> getAllSlots() { return new ArrayList<>(slots.values()); }
    public synchronized List<ElectricVehicle> getAllVehicles() { return new ArrayList<>(vehicles.values()); }
    public synchronized List<Reservation> getAllReservations() { return new ArrayList<>(reservations.values()); }
    public synchronized ChargingStation getStation(int id) { return stations.get(id); }
    public synchronized Charger getCharger(int id) { return chargers.get(id); }
}
