CREATE DATABASE IF NOT EXISTS ev_charging_hub;
USE ev_charging_hub;

CREATE TABLE IF NOT EXISTS stations (
    station_id INT PRIMARY KEY,
    station_name VARCHAR(120) NOT NULL,
    location VARCHAR(150) NOT NULL
);

CREATE TABLE IF NOT EXISTS chargers (
    charger_id INT PRIMARY KEY,
    station_id INT NOT NULL,
    connector_type VARCHAR(20) NOT NULL,
    power_kw DOUBLE NOT NULL CHECK (power_kw > 0),
    rate_per_hour DOUBLE NOT NULL CHECK (rate_per_hour > 0),
    CONSTRAINT fk_charger_station FOREIGN KEY (station_id) REFERENCES stations(station_id) ON DELETE CASCADE,
    CONSTRAINT chk_connector CHECK (connector_type IN ('CCS2', 'TYPE2', 'CHADEMO', 'GB_T'))
);

CREATE TABLE IF NOT EXISTS charging_slots (
    slot_id INT PRIMARY KEY,
    charger_id INT NOT NULL,
    slot_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    booked BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_slot_charger FOREIGN KEY (charger_id) REFERENCES chargers(charger_id) ON DELETE CASCADE,
    CONSTRAINT chk_slot_time CHECK (end_time > start_time),
    UNIQUE (charger_id, slot_date, start_time)
);

CREATE TABLE IF NOT EXISTS vehicles (
    vehicle_number VARCHAR(30) PRIMARY KEY,
    owner_name VARCHAR(100) NOT NULL,
    model_name VARCHAR(100) NOT NULL,
    connector_type VARCHAR(20) NOT NULL,
    battery_kwh DOUBLE NOT NULL CHECK (battery_kwh > 0),
    CONSTRAINT chk_veh_connector CHECK (connector_type IN ('CCS2', 'TYPE2', 'CHADEMO', 'GB_T'))
);

CREATE TABLE IF NOT EXISTS reservations (
    reservation_id INT PRIMARY KEY,
    vehicle_number VARCHAR(30) NOT NULL,
    station_id INT NOT NULL,
    charger_id INT NOT NULL,
    slot_id INT NOT NULL UNIQUE,
    res_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    duration_min INT NOT NULL CHECK (duration_min > 0),
    estimated_cost DOUBLE NOT NULL CHECK (estimated_cost >= 0),
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_res_vehicle FOREIGN KEY (vehicle_number) REFERENCES vehicles(vehicle_number),
    CONSTRAINT fk_res_station FOREIGN KEY (station_id) REFERENCES stations(station_id),
    CONSTRAINT fk_res_charger FOREIGN KEY (charger_id) REFERENCES chargers(charger_id),
    CONSTRAINT fk_res_slot FOREIGN KEY (slot_id) REFERENCES charging_slots(slot_id),
    CONSTRAINT chk_res_status CHECK (status IN ('CONFIRMED', 'COMPLETED', 'CANCELLED'))
);
