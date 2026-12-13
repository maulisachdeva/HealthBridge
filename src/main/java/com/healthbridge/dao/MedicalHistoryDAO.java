
package com.healthbridge.dao;

import com.healthbridge.model.Patient;
import com.healthbridge.model.Appointment;
import com.healthbridge.model.MedicalRecord;
import com.healthbridge.model.Prescription;
import com.healthbridge.model.Bill;
import com.healthbridge.model.Payment;
import com.healthbridge.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class MedicalHistoryDAO {

    // 1. GET PATIENT DETAILS
    public Patient getPatientDetails(int patientId) {

        String sql = "SELECT * FROM patients WHERE patient_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, patientId);

            try (ResultSet rs = pst.executeQuery()) {

                if (rs.next()) {

                    Patient patient = new Patient();

                    patient.setPatientId(rs.getInt("patient_id"));
                    patient.setName(rs.getString("name"));
                    patient.setAge(rs.getInt("age"));
                    patient.setGender(rs.getString("gender"));
                    patient.setPhone(rs.getString("phone"));
                    patient.setEmail(rs.getString("email"));
                    patient.setAddress(rs.getString("address"));

                    return patient;
                }
            }

        } catch (SQLException e) {
            System.out.println("Error fetching patient details: " + e.getMessage());
            e.printStackTrace();
        }

        return null;
    }


    // 2. GET ALL APPOINTMENTS OF A PATIENT
    public List<Appointment> getAppointmentsByPatientId(int patientId) {

        List<Appointment> appointments = new ArrayList<>();

        String sql =
                "SELECT a.*, p.name AS patient_name, d.name AS doctor_name " +
                        "FROM appointments a " +
                        "JOIN patients p ON a.patient_id = p.patient_id " +
                        "JOIN doctors d ON a.doctor_id = d.doctor_id " +
                        "WHERE a.patient_id = ? " +
                        "ORDER BY a.appointment_date DESC, a.token_number DESC";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, patientId);

            try (ResultSet rs = pst.executeQuery()) {

                while (rs.next()) {

                    Appointment appointment = new Appointment();

                    appointment.setAppointmentId(rs.getInt("appointment_id"));
                    appointment.setPatientId(rs.getInt("patient_id"));
                    appointment.setDoctorId(rs.getInt("doctor_id"));

                    appointment.setAppointmentType(
                            rs.getString("appointment_type"));

                    appointment.setAppointmentDate(
                            rs.getDate("appointment_date").toLocalDate());

                    java.sql.Time time = rs.getTime("appointment_time");

                    if (time != null) {
                        appointment.setAppointmentTime(time.toLocalTime());
                    }

                    appointment.setTokenNumber(rs.getInt("token_number"));
                    appointment.setPriority(rs.getString("priority"));
                    appointment.setStatus(rs.getString("status"));
                    appointment.setReason(rs.getString("reason"));

                    appointment.setPatientName(rs.getString("patient_name"));
                    appointment.setDoctorName(rs.getString("doctor_name"));

                    appointments.add(appointment);
                }
            }

        } catch (SQLException e) {
            System.out.println("Error fetching appointments: " + e.getMessage());
            e.printStackTrace();
        }

        return appointments;
    }


    // 3. GET ALL MEDICAL RECORDS OF A PATIENT
    public List<MedicalRecord> getMedicalRecordsByPatientId(int patientId) {

        List<MedicalRecord> records = new ArrayList<>();

        String sql =
                "SELECT * FROM medical_records " +
                        "WHERE patient_id = ? " +
                        "ORDER BY record_date DESC, record_id DESC";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, patientId);

            try (ResultSet rs = pst.executeQuery()) {

                while (rs.next()) {

                    MedicalRecord record = new MedicalRecord();

                    record.setRecordId(rs.getInt("record_id"));
                    record.setPatientId(rs.getInt("patient_id"));
                    record.setDoctorId(rs.getInt("doctor_id"));
                    record.setAppointmentId(rs.getInt("appointment_id"));

                    record.setSymptoms(rs.getString("symptoms"));
                    record.setDiagnosis(rs.getString("diagnosis"));
                    record.setTreatment(rs.getString("treatment"));
                    record.setRecordDate(rs.getDate("record_date"));

                    records.add(record);
                }
            }

        } catch (SQLException e) {
            System.out.println("Error fetching medical records: " + e.getMessage());
            e.printStackTrace();
        }

        return records;
    }


    // 4. GET ALL PRESCRIPTIONS OF A PATIENT
    public List<Prescription> getPrescriptionsByPatientId(int patientId) {

        List<Prescription> prescriptions = new ArrayList<>();

        String sql =
                "SELECT pr.* " +
                        "FROM prescriptions pr " +
                        "JOIN medical_records mr ON pr.record_id = mr.record_id " +
                        "WHERE mr.patient_id = ? " +
                        "ORDER BY pr.prescription_id DESC";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, patientId);

            try (ResultSet rs = pst.executeQuery()) {

                while (rs.next()) {

                    Prescription prescription = new Prescription();

                    prescription.setPrescriptionId(
                            rs.getInt("prescription_id"));

                    prescription.setRecordId(rs.getInt("record_id"));
                    prescription.setMedicineName(rs.getString("medicine_name"));
                    prescription.setDosage(rs.getString("dosage"));
                    prescription.setFrequency(rs.getString("frequency"));
                    prescription.setDuration(rs.getString("duration"));
                    prescription.setInstructions(rs.getString("instructions"));

                    prescriptions.add(prescription);
                }
            }

        } catch (SQLException e) {
            System.out.println("Error fetching prescriptions: " + e.getMessage());
            e.printStackTrace();
        }

        return prescriptions;
    }


    // 5. GET ALL BILLS OF A PATIENT
    public List<Bill> getBillsByPatientId(int patientId) {

        List<Bill> bills = new ArrayList<>();

        String sql =
                "SELECT * FROM bills " +
                        "WHERE patient_id = ? " +
                        "ORDER BY bill_date DESC, bill_id DESC";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, patientId);

            try (ResultSet rs = pst.executeQuery()) {

                while (rs.next()) {

                    Bill bill = new Bill();

                    bill.setBillId(rs.getInt("bill_id"));
                    bill.setPatientId(rs.getInt("patient_id"));
                    bill.setAppointmentId(rs.getInt("appointment_id"));

                    bill.setConsultationCharge(
                            rs.getDouble("consultation_charge"));

                    bill.setMedicineCharge(
                            rs.getDouble("medicine_charge"));

                    bill.setOtherCharge(
                            rs.getDouble("other_charge"));

                    bill.setTotalAmount(rs.getDouble("total_amount"));
                    bill.setPaymentStatus(rs.getString("payment_status"));

                    bill.setBillDate(rs.getDate("bill_date").toLocalDate());

                    bills.add(bill);
                }
            }

        } catch (SQLException e) {
            System.out.println("Error fetching bills: " + e.getMessage());
            e.printStackTrace();
        }

        return bills;
    }


    // 6. GET ALL PAYMENTS MADE BY A PATIENT
    public List<Payment> getPaymentsByPatientId(int patientId) {

        List<Payment> payments = new ArrayList<>();

        String sql =
                "SELECT p.* " +
                        "FROM payments p " +
                        "JOIN bills b ON p.bill_id = b.bill_id " +
                        "WHERE b.patient_id = ? " +
                        "ORDER BY p.payment_date DESC, p.payment_id DESC";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, patientId);

            try (ResultSet rs = pst.executeQuery()) {

                while (rs.next()) {

                    Payment payment = new Payment();

                    payment.setPaymentId(rs.getInt("payment_id"));
                    payment.setBillId(rs.getInt("bill_id"));
                    payment.setAmountPaid(rs.getDouble("amount_paid"));

                    payment.setPaymentMethod(
                            rs.getString("payment_method"));

                    payment.setTransactionReference(
                            rs.getString("transaction_reference"));

                    payment.setPaymentStatus(
                            rs.getString("payment_status"));

                    Timestamp timestamp = rs.getTimestamp("payment_date");

                    if (timestamp != null) {
                        payment.setPaymentDate(timestamp.toLocalDateTime());
                    }

                    payments.add(payment);
                }
            }

        } catch (SQLException e) {
            System.out.println("Error fetching payments: " + e.getMessage());
            e.printStackTrace();
        }

        return payments;
    }


    // 7. GET TOTAL SUCCESSFUL PAYMENT AMOUNT FOR A BILL
    public double getTotalPaidByBillId(int billId) {

        String sql =
                "SELECT COALESCE(SUM(amount_paid), 0) " +
                        "FROM payments " +
                        "WHERE bill_id = ? AND payment_status = 'SUCCESS'";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, billId);

            try (ResultSet rs = pst.executeQuery()) {

                if (rs.next()) {
                    return rs.getDouble(1);
                }
            }

        } catch (SQLException e) {
            System.out.println("Error calculating paid amount: " + e.getMessage());
            e.printStackTrace();
        }

        return 0.0;
    }


    // 8. GET REMAINING BALANCE FOR A BILL
    public double getRemainingBalance(int billId) {

        String sql =
                "SELECT b.total_amount - " +
                        "COALESCE((" +
                        "SELECT SUM(p.amount_paid) " +
                        "FROM payments p " +
                        "WHERE p.bill_id = b.bill_id " +
                        "AND p.payment_status = 'SUCCESS'" +
                        "), 0) AS remaining_balance " +
                        "FROM bills b " +
                        "WHERE b.bill_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, billId);

            try (ResultSet rs = pst.executeQuery()) {

                if (rs.next()) {
                    return Math.max(0.0, rs.getDouble("remaining_balance"));
                }
            }

        } catch (SQLException e) {
            System.out.println("Error calculating remaining balance: " + e.getMessage());
            e.printStackTrace();
        }

        return 0.0;
    }

}
