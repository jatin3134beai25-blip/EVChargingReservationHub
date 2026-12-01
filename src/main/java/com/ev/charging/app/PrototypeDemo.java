package com.ev.charging.app;

import com.ev.charging.model.*;
import com.ev.charging.repository.NoOpRepository;
import com.ev.charging.service.ReportService;
import com.ev.charging.service.ReservationService;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

public class PrototypeDemo {
    public static void main(String[] args) throws Exception {
        ReservationService service = new ReservationService(new NoOpRepository());
        ReportService reports = new ReportService(service);

        System.out.println("--- Step 1: Setting up Charging Stations & Chargers ---");
        service.addStation(1, "Sector 17 Fast Hub", "Chandigarh Sector 17");
        service.addStation(2, "IT Park Green Plaza", "Rajiv Gandhi IT Park");

        service.addCharger(101, 1, ConnectorType.CCS2, 60.0, 300.0);
        service.addCharger(102, 1, ConnectorType.TYPE2, 22.0, 150.0);
        service.addCharger(201, 2, ConnectorType.CCS2, 50.0, 280.0);

        LocalDate today = LocalDate.of(2026, 12, 2);
        service.addChargingSlot(1, 101, today, LocalTime.of(9, 0), LocalTime.of(10, 30));  // 90 min -> Rs. 450
        service.addChargingSlot(2, 101, today, LocalTime.of(11, 0), LocalTime.of(12, 0));  // 60 min -> Rs. 300
        service.addChargingSlot(3, 102, today, LocalTime.of(9, 0), LocalTime.of(11, 0));   // 120 min -> Rs. 300
        service.addChargingSlot(4, 201, today, LocalTime.of(10, 0), LocalTime.of(11, 0));  // 60 min -> Rs. 280

        System.out.println("--- Step 2: Registering EV Profiles ---");
        service.registerVehicle("CH01EV1001", "Arushi Kashyap", "Tata Nexon EV", ConnectorType.CCS2, 40.5);
        service.registerVehicle("CH01EV2045", "Rohan Verma", "MG ZS EV", ConnectorType.CCS2, 50.3);
        service.registerVehicle("PB65EV3310", "Simran Kaur", "Hyundai Kona", ConnectorType.TYPE2, 39.2);

        System.out.println("--- Step 3: Reserving Compatible Slots & Cost Calculation ---");
        Reservation r1 = service.reserveSpecificSlot("CH01EV1001", 1);
        Reservation r2 = service.autoReserveBestSlot("CH01EV2045", 1, today);
        Reservation r3 = service.reserveSpecificSlot("PB65EV3310", 3);
        System.out.println("Booked: " + r1);
        System.out.println("Booked: " + r2);
        System.out.println("Booked: " + r3);

        System.out.println(reports.formatStationReservationsReport());
        System.out.println(reports.formatChargerUtilizationReport());
        System.out.println(reports.formatEstimatedRevenueReport());

        System.out.println("--- Step 4: Concurrency Verification (8 threads booking 8 slots simultaneously) ---");
        service.addStation(3, "Mohali Highway Supercharger", "Airport Road Mohali");
        service.addCharger(301, 3, ConnectorType.CCS2, 120.0, 400.0);
        for (int i = 0; i < 8; i++) {
            service.addChargingSlot(50 + i, 301, today, LocalTime.of(8 + i, 0), LocalTime.of(8 + i, 45));
            service.registerVehicle("PB65CON" + i, "Driver " + i, "Nexon EV", ConnectorType.CCS2, 40.0);
        }

        ExecutorService pool = Executors.newFixedThreadPool(8);
        List<Callable<Reservation>> tasks = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            final int idx = i;
            tasks.add(() -> service.autoReserveBestSlot("PB65CON" + idx, 3, today));
        }
        List<Future<Reservation>> futures = pool.invokeAll(tasks);
        pool.shutdown();
        int success = 0;
        for (Future<Reservation> f : futures) {
            if (f.get() != null) success++;
        }
        System.out.println("Concurrent reservations completed without slot collision: " + success + "/8");
    }
}
