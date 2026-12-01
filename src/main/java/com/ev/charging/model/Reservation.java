package com.ev.charging.model;

import com.ev.charging.exception.InvalidInputException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class Reservation {
    private final int reservationId;
    private final String vehicleNumber;
    private final int stationId;
    private final int chargerId;
    private final int slotId;
    private final LocalDate date;
    private final LocalTime startTime;
    private final LocalTime endTime;
    private final int durationMinutes;
    private final double estimatedCost;
    private ReservationStatus status;
    private final LocalDateTime createdAt;

    public Reservation(int reservationId, String vehicleNumber, int stationId, int chargerId, int slotId,
                       LocalDate date, LocalTime startTime, LocalTime endTime, int durationMinutes,
                       double estimatedCost, ReservationStatus status, LocalDateTime createdAt) {
        if (reservationId <= 0 || stationId <= 0 || chargerId <= 0 || slotId <= 0) {
            throw new InvalidInputException("IDs must be positive.");
        }
        if (vehicleNumber == null || vehicleNumber.isBlank()) {
            throw new InvalidInputException("Vehicle number is required.");
        }
        if (date == null || startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            throw new InvalidInputException("Invalid reservation time window.");
        }
        if (durationMinutes <= 0 || estimatedCost < 0) {
            throw new InvalidInputException("Duration must be positive and cost non-negative.");
        }
        this.reservationId = reservationId;
        this.vehicleNumber = vehicleNumber.trim().toUpperCase();
        this.stationId = stationId;
        this.chargerId = chargerId;
        this.slotId = slotId;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.durationMinutes = durationMinutes;
        this.estimatedCost = estimatedCost;
        this.status = status == null ? ReservationStatus.CONFIRMED : status;
        this.createdAt = createdAt == null ? LocalDateTime.now() : createdAt;
    }

    public int getReservationId() { return reservationId; }
    public String getVehicleNumber() { return vehicleNumber; }
    public int getStationId() { return stationId; }
    public int getChargerId() { return chargerId; }
    public int getSlotId() { return slotId; }
    public LocalDate getDate() { return date; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public int getDurationMinutes() { return durationMinutes; }
    public double getEstimatedCost() { return estimatedCost; }
    public ReservationStatus getStatus() { return status; }
    public void setStatus(ReservationStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public boolean overlaps(int otherChargerId, LocalDate otherDate, LocalTime otherStart, LocalTime otherEnd) {
        if (this.status == ReservationStatus.CANCELLED) {
            return false;
        }
        if (this.chargerId != otherChargerId || !this.date.equals(otherDate)) {
            return false;
        }
        return this.startTime.isBefore(otherEnd) && otherStart.isBefore(this.endTime);
    }

    @Override
    public String toString() {
        return String.format("Res #%d | Vehicle: %s | Station %d / Charger %d | %s %s-%s (%d min) | Est: Rs. %.2f | %s",
                reservationId, vehicleNumber, stationId, chargerId, date, startTime, endTime,
                durationMinutes, estimatedCost, status);
    }
}
