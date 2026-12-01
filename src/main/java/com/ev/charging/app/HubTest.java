package com.ev.charging.app;

import com.ev.charging.exception.InvalidInputException;
import com.ev.charging.exception.ReservationException;
import com.ev.charging.model.*;
import com.ev.charging.repository.NoOpRepository;
import com.ev.charging.service.ReportService;
import com.ev.charging.service.ReservationService;

import java.time.LocalDate;
import java.time.LocalTime;

public class HubTest {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        test("T1: Negative charger rate throws InvalidInputException", () -> {
            try {
                new Charger(1, 1, ConnectorType.CCS2, 50.0, -100.0);
                throw new AssertionError("Expected InvalidInputException");
            } catch (InvalidInputException expected) {}
        });

        test("T2: Overlapping charging slots on same charger throws ReservationException", () -> {
            ReservationService s = new ReservationService(new NoOpRepository());
            s.addStation(1, "Hub A", "Sector 17");
            s.addCharger(10, 1, ConnectorType.CCS2, 50.0, 200.0);
            LocalDate d = LocalDate.of(2026, 12, 5);
            s.addChargingSlot(1, 10, d, LocalTime.of(10, 0), LocalTime.of(11, 30));
            try {
                s.addChargingSlot(2, 10, d, LocalTime.of(11, 0), LocalTime.of(12, 0));
                throw new AssertionError("Expected ReservationException");
            } catch (ReservationException expected) {}
        });

        test("T3: Incompatible connector booking throws ReservationException", () -> {
            ReservationService s = new ReservationService(new NoOpRepository());
            s.addStation(1, "Hub A", "Sector 17");
            s.addCharger(10, 1, ConnectorType.CHADEMO, 50.0, 200.0);
            LocalDate d = LocalDate.of(2026, 12, 5);
            s.addChargingSlot(1, 10, d, LocalTime.of(10, 0), LocalTime.of(11, 0));
            s.registerVehicle("CH01EV01", "Arushi", "Nexon", ConnectorType.CCS2, 40.0);
            try {
                s.reserveSpecificSlot("CH01EV01", 1);
                throw new AssertionError("Expected ReservationException");
            } catch (ReservationException expected) {}
        });

        test("T4: Double-booking same slot throws ReservationException", () -> {
            ReservationService s = new ReservationService(new NoOpRepository());
            s.addStation(1, "Hub A", "Sector 17");
            s.addCharger(10, 1, ConnectorType.CCS2, 50.0, 240.0);
            LocalDate d = LocalDate.of(2026, 12, 5);
            s.addChargingSlot(1, 10, d, LocalTime.of(10, 0), LocalTime.of(11, 0));
            s.registerVehicle("CH01EV01", "Arushi", "Nexon", ConnectorType.CCS2, 40.0);
            s.registerVehicle("CH01EV02", "Rohan", "ZS EV", ConnectorType.CCS2, 50.0);
            s.reserveSpecificSlot("CH01EV01", 1);
            try {
                s.reserveSpecificSlot("CH01EV02", 1);
                throw new AssertionError("Expected ReservationException");
            } catch (ReservationException expected) {}
        });

        test("T5: Estimated charging cost scales accurately with duration", () -> {
            ReservationService s = new ReservationService(new NoOpRepository());
            s.addStation(1, "Hub A", "Sector 17");
            s.addCharger(10, 1, ConnectorType.CCS2, 60.0, 300.0); // Rs 300/hr -> 90 min = Rs 450
            LocalDate d = LocalDate.of(2026, 12, 5);
            s.addChargingSlot(1, 10, d, LocalTime.of(9, 0), LocalTime.of(10, 30));
            s.registerVehicle("CH01EV01", "Arushi", "Nexon", ConnectorType.CCS2, 40.0);
            Reservation r = s.reserveSpecificSlot("CH01EV01", 1);
            if (Math.abs(r.getEstimatedCost() - 450.0) > 0.01) {
                throw new AssertionError("Expected 450.0, got " + r.getEstimatedCost());
            }
        });

        test("T6: Auto-reserve picks earliest compatible available slot", () -> {
            ReservationService s = new ReservationService(new NoOpRepository());
            s.addStation(1, "Hub A", "Sector 17");
            s.addCharger(10, 1, ConnectorType.TYPE2, 22.0, 120.0);
            s.addCharger(11, 1, ConnectorType.CCS2, 60.0, 300.0);
            LocalDate d = LocalDate.of(2026, 12, 5);
            s.addChargingSlot(1, 10, d, LocalTime.of(8, 0), LocalTime.of(9, 0));   // TYPE2 (incompatible)
            s.addChargingSlot(2, 11, d, LocalTime.of(10, 0), LocalTime.of(11, 0)); // CCS2 (compatible)
            s.registerVehicle("CH01EV01", "Arushi", "Nexon", ConnectorType.CCS2, 40.0);
            Reservation r = s.autoReserveBestSlot("CH01EV01", 1, d);
            if (r.getSlotId() != 2) {
                throw new AssertionError("Expected slot 2, got " + r.getSlotId());
            }
        });

        test("T7: Cancelling reservation frees slot and excludes from active revenue", () -> {
            ReservationService s = new ReservationService(new NoOpRepository());
            ReportService rep = new ReportService(s);
            s.addStation(1, "Hub A", "Sector 17");
            s.addCharger(10, 1, ConnectorType.CCS2, 60.0, 300.0);
            LocalDate d = LocalDate.of(2026, 12, 5);
            s.addChargingSlot(1, 10, d, LocalTime.of(9, 0), LocalTime.of(10, 0));
            s.registerVehicle("CH01EV01", "Arushi", "Nexon", ConnectorType.CCS2, 40.0);
            Reservation r = s.reserveSpecificSlot("CH01EV01", 1);
            s.cancelReservation(r.getReservationId());
            if (s.getAllSlots().get(0).isBooked()) {
                throw new AssertionError("Slot should be unbooked after cancellation");
            }
            if (!rep.formatEstimatedRevenueReport().contains("Rs. 0.00")) {
                throw new AssertionError("Cancelled reservation should not count toward revenue");
            }
        });

        test("T8: Same vehicle cannot double-book overlapping slots on same date", () -> {
            ReservationService s = new ReservationService(new NoOpRepository());
            s.addStation(1, "Hub A", "Sector 17");
            s.addCharger(10, 1, ConnectorType.CCS2, 60.0, 300.0);
            s.addCharger(11, 1, ConnectorType.CCS2, 60.0, 300.0);
            LocalDate d = LocalDate.of(2026, 12, 5);
            s.addChargingSlot(1, 10, d, LocalTime.of(9, 0), LocalTime.of(10, 0));
            s.addChargingSlot(2, 11, d, LocalTime.of(9, 30), LocalTime.of(10, 30));
            s.registerVehicle("CH01EV01", "Arushi", "Nexon", ConnectorType.CCS2, 40.0);
            s.reserveSpecificSlot("CH01EV01", 1);
            try {
                s.reserveSpecificSlot("CH01EV01", 2);
                throw new AssertionError("Expected ReservationException for overlapping vehicle booking");
            } catch (ReservationException expected) {}
        });

        System.out.println("
Test Summary: " + passed + " PASSED, " + failed + " FAILED");
        if (failed > 0) System.exit(1);
    }

    @FunctionalInterface
    interface ThrowingRunnable { void run() throws Exception; }

    private static void test(String name, ThrowingRunnable r) {
        try {
            r.run();
            passed++;
            System.out.println("[PASS] " + name);
        } catch (Throwable t) {
            failed++;
            System.out.println("[FAIL] " + name + " -> " + t.getMessage());
        }
    }
}
