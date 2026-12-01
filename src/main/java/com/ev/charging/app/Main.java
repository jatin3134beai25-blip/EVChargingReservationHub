package com.ev.charging.app;

import com.ev.charging.exception.InvalidInputException;
import com.ev.charging.exception.RepositoryException;
import com.ev.charging.exception.ReservationException;
import com.ev.charging.model.*;
import com.ev.charging.repository.*;
import com.ev.charging.service.ReportService;
import com.ev.charging.service.ReservationService;

import java.io.File;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        ReservationRepository repo;
        File props = new File("db.properties");
        if (props.exists()) {
            try {
                repo = new JdbcReservationRepository(new DatabaseManager("db.properties"));
                System.out.println("MySQL connection successful. Loaded existing records from database.");
            } catch (RepositoryException e) {
                System.out.println("Database connection warning (" + e.getMessage() + "). Falling back to in-memory mode.");
                repo = new NoOpRepository();
            }
        } else {
            System.out.println("db.properties not found. Running in in-memory mode.");
            repo = new NoOpRepository();
        }

        ReservationService service = new ReservationService(repo);
        service.loadFromRepository();
        ReportService reportService = new ReportService(service);

        Scanner sc = new Scanner(System.in);
        while (true) {
            printMenu();
            System.out.print("Enter choice: ");
            String choice = sc.nextLine().trim();
            if ("0".equals(choice)) {
                System.out.println("Exiting EV Charging Slot Reservation Hub. Goodbye!");
                break;
            }
            try {
                handleChoice(choice, sc, service, reportService);
            } catch (InvalidInputException | ReservationException | RepositoryException e) {
                System.out.println("Operation failed: " + e.getMessage());
            } catch (NumberFormatException e) {
                System.out.println("Operation failed: Please enter a valid numeric value.");
            } catch (DateTimeParseException e) {
                System.out.println("Operation failed: Invalid date/time format (use YYYY-MM-DD and HH:MM).");
            } catch (Exception e) {
                System.out.println("Unexpected error: " + e.getMessage());
            }
        }
    }

    private static void printMenu() {
        System.out.println("
====================================================");
        System.out.println("         EV CHARGING SLOT RESERVATION HUB");
        System.out.println("====================================================");
        System.out.println("1. Add charging station");
        System.out.println("2. Add charger to station");
        System.out.println("3. Add available charging time slot");
        System.out.println("4. Register electric vehicle (EV) profile");
        System.out.println("5. Find compatible available slots for EV");
        System.out.println("6. Reserve a specific charging slot");
        System.out.println("7. Auto-reserve best compatible slot");
        System.out.println("8. Cancel reservation");
        System.out.println("9. View stations, chargers & EVs");
        System.out.println("10. Station-wise reservations report");
        System.out.println("11. Charger utilization report");
        System.out.println("12. Estimated revenue report");
        System.out.println("13. Import EV profiles from CSV");
        System.out.println("14. Export revenue report to CSV");
        System.out.println("0. Exit");
    }

    private static void handleChoice(String choice, Scanner sc, ReservationService service, ReportService reportService)
            throws Exception {
        switch (choice) {
            case "1" -> {
                System.out.print("Station ID: ");
                int id = Integer.parseInt(sc.nextLine().trim());
                System.out.print("Station name: ");
                String name = sc.nextLine();
                System.out.print("Location: ");
                String loc = sc.nextLine();
                ChargingStation st = service.addStation(id, name, loc);
                System.out.println("Added: " + st);
            }
            case "2" -> {
                System.out.print("Charger ID: ");
                int cid = Integer.parseInt(sc.nextLine().trim());
                System.out.print("Station ID: ");
                int sid = Integer.parseInt(sc.nextLine().trim());
                System.out.print("Connector type (CCS2/TYPE2/CHADEMO/GB_T): ");
                ConnectorType type = ConnectorType.fromString(sc.nextLine());
                System.out.print("Power output (kW): ");
                double kw = Double.parseDouble(sc.nextLine().trim());
                System.out.print("Charging rate (Rs./hour): ");
                double rate = Double.parseDouble(sc.nextLine().trim());
                Charger ch = service.addCharger(cid, sid, type, kw, rate);
                System.out.println("Added: " + ch);
            }
            case "3" -> {
                System.out.print("Slot ID: ");
                int slotId = Integer.parseInt(sc.nextLine().trim());
                System.out.print("Charger ID: ");
                int cid = Integer.parseInt(sc.nextLine().trim());
                System.out.print("Date (YYYY-MM-DD): ");
                LocalDate date = LocalDate.parse(sc.nextLine().trim());
                System.out.print("Start time (HH:MM): ");
                LocalTime start = LocalTime.parse(sc.nextLine().trim());
                System.out.print("End time (HH:MM): ");
                LocalTime end = LocalTime.parse(sc.nextLine().trim());
                ChargingSlot sl = service.addChargingSlot(slotId, cid, date, start, end);
                System.out.println("Added: " + sl);
            }
            case "4" -> {
                System.out.print("Vehicle number (e.g., CH01EV1001): ");
                String vehNo = sc.nextLine();
                System.out.print("Owner name: ");
                String owner = sc.nextLine();
                System.out.print("EV model name: ");
                String model = sc.nextLine();
                System.out.print("Supported connector (CCS2/TYPE2/CHADEMO/GB_T): ");
                ConnectorType type = ConnectorType.fromString(sc.nextLine());
                System.out.print("Battery capacity (kWh): ");
                double kwh = Double.parseDouble(sc.nextLine().trim());
                ElectricVehicle ev = service.registerVehicle(vehNo, owner, model, type, kwh);
                System.out.println("Registered: " + ev);
            }
            case "5" -> {
                System.out.print("Vehicle number: ");
                String vehNo = sc.nextLine();
                System.out.print("Station ID: ");
                int sid = Integer.parseInt(sc.nextLine().trim());
                System.out.print("Date (YYYY-MM-DD): ");
                LocalDate date = LocalDate.parse(sc.nextLine().trim());
                List<ChargingSlot> matches = service.findCompatibleAvailableSlots(vehNo, sid, date);
                if (matches.isEmpty()) {
                    System.out.println("No compatible available slots found.");
                } else {
                    matches.forEach(System.out::println);
                }
            }
            case "6" -> {
                System.out.print("Vehicle number: ");
                String vehNo = sc.nextLine();
                System.out.print("Slot ID to reserve: ");
                int slotId = Integer.parseInt(sc.nextLine().trim());
                Reservation r = service.reserveSpecificSlot(vehNo, slotId);
                System.out.println("CONFIRMED: " + r);
            }
            case "7" -> {
                System.out.print("Vehicle number: ");
                String vehNo = sc.nextLine();
                System.out.print("Station ID: ");
                int sid = Integer.parseInt(sc.nextLine().trim());
                System.out.print("Date (YYYY-MM-DD): ");
                LocalDate date = LocalDate.parse(sc.nextLine().trim());
                Reservation r = service.autoReserveBestSlot(vehNo, sid, date);
                System.out.println("AUTO-CONFIRMED: " + r);
            }
            case "8" -> {
                System.out.print("Reservation ID to cancel: ");
                int resId = Integer.parseInt(sc.nextLine().trim());
                service.cancelReservation(resId);
                System.out.println("Reservation #" + resId + " cancelled and slot released.");
            }
            case "9" -> {
                System.out.println("--- Stations ---");
                service.getAllStations().forEach(System.out::println);
                System.out.println("--- Chargers ---");
                service.getAllChargers().forEach(System.out::println);
                System.out.println("--- Registered EVs ---");
                service.getAllVehicles().forEach(System.out::println);
            }
            case "10" -> System.out.println(reportService.formatStationReservationsReport());
            case "11" -> System.out.println(reportService.formatChargerUtilizationReport());
            case "12" -> System.out.println(reportService.formatEstimatedRevenueReport());
            case "13" -> {
                System.out.print("CSV file path (default data/sample_vehicles.csv): ");
                String path = sc.nextLine().trim();
                if (path.isEmpty()) path = "data/sample_vehicles.csv";
                int count = service.importVehiclesFromCsv(path);
                System.out.println("Imported " + count + " EV profiles from " + path);
            }
            case "14" -> {
                System.out.print("Output CSV path (default revenue_report.csv): ");
                String path = sc.nextLine().trim();
                if (path.isEmpty()) path = "revenue_report.csv";
                reportService.exportRevenueReportToCsv(path);
                System.out.println("Revenue report exported to " + path);
            }
            default -> System.out.println("Invalid option. Please choose 0-14.");
        }
    }
}
