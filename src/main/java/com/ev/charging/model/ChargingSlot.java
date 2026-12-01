package com.ev.charging.model;

import com.ev.charging.exception.InvalidInputException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;

public class ChargingSlot {
    private final int slotId;
    private final int chargerId;
    private final LocalDate date;
    private final LocalTime startTime;
    private final LocalTime endTime;
    private boolean booked;

    public ChargingSlot(int slotId, int chargerId, LocalDate date, LocalTime startTime, LocalTime endTime) {
        this(slotId, chargerId, date, startTime, endTime, false);
    }

    public ChargingSlot(int slotId, int chargerId, LocalDate date, LocalTime startTime, LocalTime endTime, boolean booked) {
        if (slotId <= 0 || chargerId <= 0) {
            throw new InvalidInputException("Slot ID and Charger ID must be positive.");
        }
        if (date == null || startTime == null || endTime == null) {
            throw new InvalidInputException("Date, start time, and end time are required.");
        }
        if (!endTime.isAfter(startTime)) {
            throw new InvalidInputException("End time must be after start time.");
        }
        this.slotId = slotId;
        this.chargerId = chargerId;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.booked = booked;
    }

    public int getSlotId() { return slotId; }
    public int getChargerId() { return chargerId; }
    public LocalDate getDate() { return date; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public boolean isBooked() { return booked; }
    public void setBooked(boolean booked) { this.booked = booked; }

    public int getDurationMinutes() {
        return (int) Duration.between(startTime, endTime).toMinutes();
    }

    public boolean overlaps(int otherChargerId, LocalDate otherDate, LocalTime otherStart, LocalTime otherEnd) {
        if (this.chargerId != otherChargerId || !this.date.equals(otherDate)) {
            return false;
        }
        return this.startTime.isBefore(otherEnd) && otherStart.isBefore(this.endTime);
    }

    @Override
    public String toString() {
        return String.format("Slot %d [Charger %d] | %s | %s-%s (%d min) | %s",
                slotId, chargerId, date, startTime, endTime, getDurationMinutes(), booked ? "BOOKED" : "AVAILABLE");
    }
}
