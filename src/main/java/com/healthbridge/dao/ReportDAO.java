package com.healthbridge.dao;

import com.healthbridge.util.DBConnection;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Read-only queries for the Daily Clinic Reports screen.
 *
 * Every method throws SQLException (like AppointmentDAO), so that a lost
 * connection is shown as an error and not as a report full of zeros.
 */
public class ReportDAO {

    // Appointments are counted by the day they are FOR (appointment_date),
    // not the day they were typed into the system (created_at).
    private static final String APPOINTMENT_SQL = """
            SELECT COUNT(*) AS total,
                   COALESCE(SUM(CASE WHEN status = 'COMPLETED'   THEN 1 ELSE 0 END), 0) AS completed,
                   COALESCE(SUM(CASE WHEN status = 'CANCELLED'   THEN 1 ELSE 0 END), 0) AS cancelled,
                   COALESCE(SUM(CASE WHEN status = 'WAITING'     THEN 1 ELSE 0 END), 0) AS waiting,
                   COALESCE(SUM(CASE WHEN status = 'IN_PROGRESS' THEN 1 ELSE 0 END), 0) AS in_progress,
                   COALESCE(SUM(CASE WHEN appointment_type = 'SCHEDULED' THEN 1 ELSE 0 END), 0) AS scheduled,
                   COALESCE(SUM(CASE WHEN appointment_type = 'WALK_IN'   THEN 1 ELSE 0 END), 0) AS walk_in
            FROM appointments
            WHERE appointment_date = ?
            """;

    // "Visited" means the patient was actually called in to the doctor.
    private static final String PATIENT_SQL = """
            SELECT COUNT(DISTINCT CASE WHEN status IN ('IN_PROGRESS', 'COMPLETED')
                                       THEN patient_id END) AS visited,
                   COUNT(DISTINCT patient_id) AS unique_patients
            FROM appointments
            WHERE appointment_date = ?
            """;

    // The inner query makes ONE row per bill (adding up its payments),
    // so a bill with three payments is still counted and summed only once.
    private static final String BILL_SQL = """
            SELECT COUNT(*) AS total_bills,
                   COALESCE(SUM(total_amount), 0) AS billed,
                   COALESCE(SUM(GREATEST(total_amount - paid, 0)), 0) AS pending,
                   COALESCE(SUM(CASE WHEN paid >= total_amount THEN 1 ELSE 0 END), 0) AS fully_paid,
                   COALESCE(SUM(CASE WHEN paid > 0 AND paid < total_amount THEN 1 ELSE 0 END), 0) AS partly_paid,
                   COALESCE(SUM(CASE WHEN paid = 0 AND total_amount > 0 THEN 1 ELSE 0 END), 0) AS unpaid
            FROM (
                SELECT b.bill_id, b.total_amount,
                       COALESCE(SUM(p.amount_paid), 0) AS paid
                FROM bills b
                LEFT JOIN payments p
                       ON p.bill_id = b.bill_id AND p.payment_status = 'SUCCESS'
                WHERE b.bill_date = ?
                GROUP BY b.bill_id, b.total_amount
            ) AS bill_totals
            """;

    // Money received on the day, whichever day the bill was made.
    // payment_date is a TIMESTAMP, so we use a date range.
    private static final String REVENUE_SQL = """
            SELECT COALESCE(SUM(amount_paid), 0) AS revenue
            FROM payments
            WHERE payment_status = 'SUCCESS'
              AND payment_date >= ?
              AND payment_date < ?
            """;

    // The patient is taken from the appointment, because the medical record
    // form lets staff type the patient ID separately.
    private static final String DIAGNOSIS_SQL = """
            SELECT TRIM(m.diagnosis) AS diagnosis_name,
                   COUNT(DISTINCT a.patient_id) AS patient_count
            FROM medical_records m
            JOIN appointments a ON a.appointment_id = m.appointment_id
            WHERE a.appointment_date = ?
              AND a.status <> 'CANCELLED'
              AND TRIM(m.diagnosis) <> ''
            GROUP BY diagnosis_name
            ORDER BY patient_count DESC, diagnosis_name ASC
            """;


    // 1. Appointment counts for the date
    public Map<String, Integer> getAppointmentStatistics(LocalDate date) throws SQLException {

        requireDate(date);

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(APPOINTMENT_SQL)) {

            ps.setDate(1, Date.valueOf(date));

            try (ResultSet rs = ps.executeQuery()) {
                rs.next(); // an aggregate query always returns one row

                Map<String, Integer> stats = new LinkedHashMap<>();
                stats.put("total", rs.getInt("total"));
                stats.put("completed", rs.getInt("completed"));
                stats.put("cancelled", rs.getInt("cancelled"));
                stats.put("waiting", rs.getInt("waiting"));
                stats.put("inProgress", rs.getInt("in_progress"));
                stats.put("scheduled", rs.getInt("scheduled"));
                stats.put("walkIn", rs.getInt("walk_in"));
                return stats;
            }
        }
    }


    // 2. Patient counts for the date
    public Map<String, Integer> getPatientStatistics(LocalDate date) throws SQLException {

        requireDate(date);

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(PATIENT_SQL)) {

            ps.setDate(1, Date.valueOf(date));

            try (ResultSet rs = ps.executeQuery()) {
                rs.next();

                Map<String, Integer> stats = new LinkedHashMap<>();
                stats.put("visitedPatients", rs.getInt("visited"));
                stats.put("uniquePatients", rs.getInt("unique_patients"));
                return stats;
            }
        }
    }


    // 3. Billing and money for the date
    public Map<String, Double> getFinancialStatistics(LocalDate date) throws SQLException {

        requireDate(date);

        Map<String, Double> stats = new LinkedHashMap<>();

        try (Connection con = DBConnection.getConnection()) {

            try (PreparedStatement ps = con.prepareStatement(BILL_SQL)) {

                ps.setDate(1, Date.valueOf(date));

                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    stats.put("totalBills", rs.getDouble("total_bills"));
                    stats.put("totalBilledAmount", rs.getDouble("billed"));
                    stats.put("pendingAmount", rs.getDouble("pending"));
                    stats.put("fullyPaidBills", rs.getDouble("fully_paid"));
                    stats.put("partiallyPaidBills", rs.getDouble("partly_paid"));
                    stats.put("unpaidBills", rs.getDouble("unpaid"));
                }
            }

            try (PreparedStatement ps = con.prepareStatement(REVENUE_SQL)) {

                // From 00:00 of the date up to (not including) 00:00 of the next day
                ps.setObject(1, date.atStartOfDay());
                ps.setObject(2, date.plusDays(1).atStartOfDay());

                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    stats.put("revenueCollected", rs.getDouble("revenue"));
                }
            }
        }

        return stats;
    }


    // 4. Diagnoses for the date, most common first
    public List<Map<String, Object>> getDiagnosisStatistics(LocalDate date) throws SQLException {

        requireDate(date);

        List<Map<String, Object>> result = new ArrayList<>();

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(DIAGNOSIS_SQL)) {

            ps.setDate(1, Date.valueOf(date));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("diagnosis", rs.getString("diagnosis_name"));
                    row.put("patientCount", rs.getInt("patient_count"));
                    result.add(row);
                }
            }
        }

        return result; // empty list (never null) when there is nothing
    }


    private static void requireDate(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("Report date is required");
        }
    }
}