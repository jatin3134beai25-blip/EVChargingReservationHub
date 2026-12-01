package com.ev.charging.service;

import com.ev.charging.model.*;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.*;
import java.util.stream.Collectors;

public class ReportService {
    private final ReservationService service;

    public ReportService(ReservationService service) {
        this.service = Objects.requireNonNull(service);
    }

    // 1. Station-wise reservations report
    public String formatStationReservationsReport() {
        List<ChargingStation> stations = service.getAllStations();
        List<Reservation> allRes = service.getAllReservations();
        if (stations.isEmpty()) {
            return "No charging stations registered.";
        }

        Map<Integer, List<Reservation>> byStation = allRes.stream()
                .collect(Collectors.groupingBy(Reservation::getStationId));

        StringBuilder sb = new StringBuilder();
        sb.append("
================ STATION-WISE RESERVATIONS REPORT ================
");
        for (ChargingStation st : stations) {
            List<Reservation> stRes = byStation.getOrDefault(st.getStationId(), Collections.emptyList()).stream()
                    .sorted(Comparator.comparing(Reservation::getDate).thenComparing(Reservation::getStartTime))
                    .collect(Collectors.toList());
            sb.append(String.format("Station %d: %s (%s) — Total Reservations: %d
",
                    st.getStationId(), st.getStationName(), st.getLocation(), stRes.size()));
            if (stRes.isEmpty()) {
                sb.append("   (No reservations recorded)
");
            } else {
                for (Reservation r : stRes) {
                    sb.append("   -> ").append(r).append("
");
                }
            }
        }
        return sb.toString();
    }

    // 2. Charger utilization report (% of available slot minutes booked)
    public String formatChargerUtilizationReport() {
        List<Charger> chargers = service.getAllChargers();
        List<ChargingSlot> allSlots = service.getAllSlots();
        if (chargers.isEmpty()) {
            return "No chargers configured.";
        }

        Map<Integer, List<ChargingSlot>> slotsByCharger = allSlots.stream()
                .collect(Collectors.groupingBy(ChargingSlot::getChargerId));

        StringBuilder sb = new StringBuilder();
        sb.append("
================= CHARGER UTILIZATION REPORT =================
");
        for (Charger ch : chargers) {
            List<ChargingSlot> chSlots = slotsByCharger.getOrDefault(ch.getChargerId(), Collections.emptyList());
            int totalMinutes = chSlots.stream().mapToInt(ChargingSlot::getDurationMinutes).sum();
            int bookedMinutes = chSlots.stream()
                    .filter(ChargingSlot::isBooked)
                    .mapToInt(ChargingSlot::getDurationMinutes)
                    .sum();
            long bookedCount = chSlots.stream().filter(ChargingSlot::isBooked).count();
            double utilization = totalMinutes == 0 ? 0.0 : (bookedMinutes * 100.0) / totalMinutes;

            sb.append(String.format("Charger %d [Station %d | %s]: %d/%d slots booked | %d/%d min (%.1f%% utilization)
",
                    ch.getChargerId(), ch.getStationId(), ch.getConnectorType(),
                    bookedCount, chSlots.size(), bookedMinutes, totalMinutes, utilization));
        }
        return sb.toString();
    }

    // 3. Estimated revenue report per station & overall
    public String formatEstimatedRevenueReport() {
        List<ChargingStation> stations = service.getAllStations();
        List<Reservation> activeRes = service.getAllReservations().stream()
                .filter(r -> r.getStatus() != ReservationStatus.CANCELLED)
                .collect(Collectors.toList());

        Map<Integer, Double> revenueByStation = activeRes.stream()
                .collect(Collectors.groupingBy(Reservation::getStationId,
                        Collectors.summingDouble(Reservation::getEstimatedCost)));

        Map<Integer, Long> countByStation = activeRes.stream()
                .collect(Collectors.groupingBy(Reservation::getStationId, Collectors.counting()));

        StringBuilder sb = new StringBuilder();
        sb.append("
================== ESTIMATED REVENUE REPORT ==================
");
        for (ChargingStation st : stations) {
            double rev = revenueByStation.getOrDefault(st.getStationId(), 0.0);
            long count = countByStation.getOrDefault(st.getStationId(), 0L);
            sb.append(String.format("Station %d (%s): %d active bookings | Estimated Revenue: Rs. %.2f
",
                    st.getStationId(), st.getStationName(), count, rev));
        }
        double totalRevenue = activeRes.stream().mapToDouble(Reservation::getEstimatedCost).sum();
        sb.append(String.format("--------------------------------------------------------------
Total Estimated Hub Revenue: Rs. %.2f
", totalRevenue));
        return sb.toString();
    }

    public void exportRevenueReportToCsv(String filePath) throws IOException {
        List<ChargingStation> stations = service.getAllStations();
        List<Reservation> activeRes = service.getAllReservations().stream()
                .filter(r -> r.getStatus() != ReservationStatus.CANCELLED)
                .collect(Collectors.toList());
        Map<Integer, Double> revenueByStation = activeRes.stream()
                .collect(Collectors.groupingBy(Reservation::getStationId,
                        Collectors.summingDouble(Reservation::getEstimatedCost)));
        Map<Integer, Long> countByStation = activeRes.stream()
                .collect(Collectors.groupingBy(Reservation::getStationId, Collectors.counting()));

        try (PrintWriter pw = new PrintWriter(new FileWriter(filePath))) {
            pw.println("station_id,station_name,location,active_reservations,estimated_revenue_inr");
            for (ChargingStation st : stations) {
                pw.printf("%d,%s,%s,%d,%.2f%n",
                        st.getStationId(),
                        st.getStationName().replace(",", " "),
                        st.getLocation().replace(",", " "),
                        countByStation.getOrDefault(st.getStationId(), 0L),
                        revenueByStation.getOrDefault(st.getStationId(), 0.0));
            }
        }
    }
}
