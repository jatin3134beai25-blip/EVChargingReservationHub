package com.ev.charging.repository;

import com.ev.charging.exception.RepositoryException;
import com.ev.charging.model.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class JdbcReservationRepository implements ReservationRepository {
    private final DatabaseManager dbManager;

    public JdbcReservationRepository(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    @Override
    public void saveStation(ChargingStation s) {
        String sql = "INSERT INTO stations (station_id, station_name, location) VALUES (?, ?, ?) " +
                     "ON DUPLICATE KEY UPDATE station_name = VALUES(station_name), location = VALUES(location)";
        try (Connection c = dbManager.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, s.getStationId());
            ps.setString(2, s.getStationName());
            ps.setString(3, s.getLocation());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Failed to save charging station " + s.getStationId(), e);
        }
    }

    @Override
    public void saveCharger(Charger ch) {
        String sql = "INSERT INTO chargers (charger_id, station_id, connector_type, power_kw, rate_per_hour) " +
                     "VALUES (?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE station_id = VALUES(station_id), " +
                     "connector_type = VALUES(connector_type), power_kw = VALUES(power_kw), rate_per_hour = VALUES(rate_per_hour)";
        try (Connection c = dbManager.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, ch.getChargerId());
            ps.setInt(2, ch.getStationId());
            ps.setString(3, ch.getConnectorType().name());
            ps.setDouble(4, ch.getPowerKw());
            ps.setDouble(5, ch.getRatePerHour());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Failed to save charger " + ch.getChargerId(), e);
        }
    }

    @Override
    public void saveSlot(ChargingSlot slot) {
        String sql = "INSERT INTO charging_slots (slot_id, charger_id, slot_date, start_time, end_time, booked) " +
                     "VALUES (?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE booked = VALUES(booked)";
        try (Connection c = dbManager.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, slot.getSlotId());
            ps.setInt(2, slot.getChargerId());
            ps.setDate(3, Date.valueOf(slot.getDate()));
            ps.setTime(4, Time.valueOf(slot.getStartTime()));
            ps.setTime(5, Time.valueOf(slot.getEndTime()));
            ps.setBoolean(6, slot.isBooked());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Failed to save charging slot " + slot.getSlotId(), e);
        }
    }

    @Override
    public void saveVehicle(ElectricVehicle v) {
        String sql = "INSERT INTO vehicles (vehicle_number, owner_name, model_name, connector_type, battery_kwh) " +
                     "VALUES (?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE owner_name = VALUES(owner_name), " +
                     "model_name = VALUES(model_name), connector_type = VALUES(connector_type), battery_kwh = VALUES(battery_kwh)";
        try (Connection c = dbManager.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, v.getVehicleNumber());
            ps.setString(2, v.getOwnerName());
            ps.setString(3, v.getModelName());
            ps.setString(4, v.getSupportedConnector().name());
            ps.setDouble(5, v.getBatteryCapacityKwh());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Failed to save vehicle " + v.getVehicleNumber(), e);
        }
    }

    @Override
    public void commitReservation(Reservation r, ChargingSlot slot) {
        String insertRes = "INSERT INTO reservations (reservation_id, vehicle_number, station_id, charger_id, slot_id, " +
                           "res_date, start_time, end_time, duration_min, estimated_cost, status, created_at) " +
                           "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        String updateSlot = "UPDATE charging_slots SET booked = TRUE WHERE slot_id = ?";
        try (Connection c = dbManager.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement psRes = c.prepareStatement(insertRes);
                 PreparedStatement psSlot = c.prepareStatement(updateSlot)) {
                psRes.setInt(1, r.getReservationId());
                psRes.setString(2, r.getVehicleNumber());
                psRes.setInt(3, r.getStationId());
                psRes.setInt(4, r.getChargerId());
                psRes.setInt(5, r.getSlotId());
                psRes.setDate(6, Date.valueOf(r.getDate()));
                psRes.setTime(7, Time.valueOf(r.getStartTime()));
                psRes.setTime(8, Time.valueOf(r.getEndTime()));
                psRes.setInt(9, r.getDurationMinutes());
                psRes.setDouble(10, r.getEstimatedCost());
                psRes.setString(11, r.getStatus().name());
                psRes.setTimestamp(12, Timestamp.valueOf(r.getCreatedAt()));
                psRes.executeUpdate();

                psSlot.setInt(1, slot.getSlotId());
                psSlot.executeUpdate();

                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Atomic commit failed for reservation #" + r.getReservationId(), e);
        }
    }

    @Override
    public void cancelReservation(Reservation r, ChargingSlot slot) {
        String updateRes = "UPDATE reservations SET status = ? WHERE reservation_id = ?";
        String updateSlot = "UPDATE charging_slots SET booked = FALSE WHERE slot_id = ?";
        try (Connection c = dbManager.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement psRes = c.prepareStatement(updateRes);
                 PreparedStatement psSlot = c.prepareStatement(updateSlot)) {
                psRes.setString(1, r.getStatus().name());
                psRes.setInt(2, r.getReservationId());
                psRes.executeUpdate();

                psSlot.setInt(1, slot.getSlotId());
                psSlot.executeUpdate();

                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Atomic cancel failed for reservation #" + r.getReservationId(), e);
        }
    }

    @Override
    public List<ChargingStation> loadStations() {
        List<ChargingStation> list = new ArrayList<>();
        String sql = "SELECT station_id, station_name, location FROM stations ORDER BY station_id";
        try (Connection c = dbManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new ChargingStation(
                        rs.getInt("station_id"),
                        rs.getString("station_name"),
                        rs.getString("location")));
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to load stations", e);
        }
        return list;
    }

    @Override
    public List<Charger> loadChargers() {
        List<Charger> list = new ArrayList<>();
        String sql = "SELECT charger_id, station_id, connector_type, power_kw, rate_per_hour FROM chargers ORDER BY charger_id";
        try (Connection c = dbManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Charger(
                        rs.getInt("charger_id"),
                        rs.getInt("station_id"),
                        ConnectorType.fromString(rs.getString("connector_type")),
                        rs.getDouble("power_kw"),
                        rs.getDouble("rate_per_hour")));
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to load chargers", e);
        }
        return list;
    }

    @Override
    public List<ChargingSlot> loadSlots() {
        List<ChargingSlot> list = new ArrayList<>();
        String sql = "SELECT slot_id, charger_id, slot_date, start_time, end_time, booked FROM charging_slots ORDER BY slot_date, start_time";
        try (Connection c = dbManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new ChargingSlot(
                        rs.getInt("slot_id"),
                        rs.getInt("charger_id"),
                        rs.getDate("slot_date").toLocalDate(),
                        rs.getTime("start_time").toLocalTime(),
                        rs.getTime("end_time").toLocalTime(),
                        rs.getBoolean("booked")));
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to load charging slots", e);
        }
        return list;
    }

    @Override
    public List<ElectricVehicle> loadVehicles() {
        List<ElectricVehicle> list = new ArrayList<>();
        String sql = "SELECT vehicle_number, owner_name, model_name, connector_type, battery_kwh FROM vehicles ORDER BY vehicle_number";
        try (Connection c = dbManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new ElectricVehicle(
                        rs.getString("vehicle_number"),
                        rs.getString("owner_name"),
                        rs.getString("model_name"),
                        ConnectorType.fromString(rs.getString("connector_type")),
                        rs.getDouble("battery_kwh")));
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to load electric vehicles", e);
        }
        return list;
    }

    @Override
    public List<Reservation> loadReservations() {
        List<Reservation> list = new ArrayList<>();
        String sql = "SELECT * FROM reservations ORDER BY reservation_id";
        try (Connection c = dbManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Reservation(
                        rs.getInt("reservation_id"),
                        rs.getString("vehicle_number"),
                        rs.getInt("station_id"),
                        rs.getInt("charger_id"),
                        rs.getInt("slot_id"),
                        rs.getDate("res_date").toLocalDate(),
                        rs.getTime("start_time").toLocalTime(),
                        rs.getTime("end_time").toLocalTime(),
                        rs.getInt("duration_min"),
                        rs.getDouble("estimated_cost"),
                        ReservationStatus.valueOf(rs.getString("status")),
                        rs.getTimestamp("created_at").toLocalDateTime()));
            }
        } catch (SQLException e) {
            throw new RepositoryException("Failed to load reservations", e);
        }
        return list;
    }
}
