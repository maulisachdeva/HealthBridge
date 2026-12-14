
package com.healthbridge.ui;

import com.healthbridge.dao.MedicalHistoryDAO;
import com.healthbridge.model.Patient;
import com.healthbridge.model.Appointment;
import com.healthbridge.model.MedicalRecord;
import com.healthbridge.model.Prescription;
import com.healthbridge.model.Bill;
import com.healthbridge.model.Payment;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MedicalHistoryPanel extends JPanel {

    private final MedicalHistoryDAO historyDAO;

    private JTextField patientIdField;
    private JTextArea patientDetailsArea;

    private JTable appointmentTable;
    private JTable medicalRecordTable;
    private JTable prescriptionTable;
    private JTable billTable;
    private JTable paymentTable;

    private DefaultTableModel appointmentModel;
    private DefaultTableModel medicalRecordModel;
    private DefaultTableModel prescriptionModel;
    private DefaultTableModel billModel;
    private DefaultTableModel paymentModel;

    public MedicalHistoryPanel() {

        historyDAO = new MedicalHistoryDAO();

        setLayout(new BorderLayout(10, 10));
        setBackground(new Color(245, 247, 250));

        initializeComponents();
    }


    // 1. INITIALIZE THE COMPLETE SCREEN
    private void initializeComponents() {

        // Main heading
        JLabel heading = new JLabel("Complete Patient Medical History");

        heading.setFont(new Font("Arial", Font.BOLD, 24));
        heading.setForeground(new Color(25, 55, 100));

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBackground(new Color(245, 247, 250));
        topPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 5, 15));

        topPanel.add(heading, BorderLayout.NORTH);

        // Search section
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchPanel.setBackground(new Color(245, 247, 250));

        JLabel patientIdLabel = new JLabel("Enter Patient ID:");

        patientIdLabel.setFont(new Font("Arial", Font.BOLD, 14));

        patientIdField = new JTextField(12);
        patientIdField.setFont(new Font("Arial", Font.PLAIN, 14));

        JButton searchButton = new JButton("Search History");

        searchButton.setBackground(new Color(35, 90, 160));
        searchButton.setForeground(Color.WHITE);
        searchButton.setFocusPainted(false);

        searchButton.addActionListener(e -> searchPatient());

        patientIdField.addActionListener(e -> searchPatient());

        searchPanel.add(patientIdLabel);
        searchPanel.add(patientIdField);
        searchPanel.add(searchButton);

        topPanel.add(searchPanel, BorderLayout.CENTER);

        add(topPanel, BorderLayout.NORTH);

        // Patient details section
        patientDetailsArea = new JTextArea(4, 30);

        patientDetailsArea.setEditable(false);
        patientDetailsArea.setFont(new Font("Arial", Font.PLAIN, 14));
        patientDetailsArea.setLineWrap(true);
        patientDetailsArea.setWrapStyleWord(true);
        patientDetailsArea.setText("Search using a Patient ID to view complete history.");

        JPanel detailsPanel = new JPanel(new BorderLayout());

        detailsPanel.setBackground(Color.WHITE);
        detailsPanel.setBorder(
                BorderFactory.createTitledBorder("Patient Information"));

        detailsPanel.add(new JScrollPane(patientDetailsArea), BorderLayout.CENTER);

        // Create tables
        appointmentModel = createTableModel(new String[]{
                "Appointment ID",
                "Doctor ID",
                "Doctor Name",
                "Type",
                "Date",
                "Time",
                "Token",
                "Priority",
                "Status",
                "Reason"
        });

        medicalRecordModel = createTableModel(new String[]{
                "Record ID",
                "Doctor ID",
                "Appointment ID",
                "Symptoms",
                "Diagnosis",
                "Treatment",
                "Record Date"
        });

        prescriptionModel = createTableModel(new String[]{
                "Prescription ID",
                "Record ID",
                "Medicine",
                "Dosage",
                "Frequency",
                "Duration",
                "Instructions"
        });

        billModel = createTableModel(new String[]{
                "Bill ID",
                "Appointment ID",
                "Consultation Charge",
                "Medicine Charge",
                "Other Charge",
                "Total Amount",
                "Amount Paid",
                "Remaining Balance",
                "Payment Status",
                "Bill Date"
        });

        paymentModel = createTableModel(new String[]{
                "Payment ID",
                "Bill ID",
                "Amount Paid",
                "Payment Method",
                "Transaction Reference",
                "Payment Status",
                "Payment Date"
        });

        appointmentTable = new JTable(appointmentModel);
        medicalRecordTable = new JTable(medicalRecordModel);
        prescriptionTable = new JTable(prescriptionModel);
        billTable = new JTable(billModel);
        paymentTable = new JTable(paymentModel);

        // Tabs
        JTabbedPane tabs = new JTabbedPane();

        tabs.addTab("Appointments", createTablePanel(appointmentTable));
        tabs.addTab("Medical Records", createTablePanel(medicalRecordTable));
        tabs.addTab("Prescriptions", createTablePanel(prescriptionTable));
        tabs.addTab("Bills", createTablePanel(billTable));
        tabs.addTab("Payments", createTablePanel(paymentTable));

        // Center section
        JPanel centerPanel = new JPanel(new BorderLayout(8, 8));

        centerPanel.setBackground(new Color(245, 247, 250));
        centerPanel.setBorder(BorderFactory.createEmptyBorder(5, 15, 15, 15));

        centerPanel.add(detailsPanel, BorderLayout.NORTH);
        centerPanel.add(tabs, BorderLayout.CENTER);

        add(centerPanel, BorderLayout.CENTER);
    }


    // 2. CREATE A NON-EDITABLE TABLE MODEL
    private DefaultTableModel createTableModel(String[] columns) {

        return new DefaultTableModel(columns, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }


    // 3. CREATE TABLE SCROLL PANEL
    private JScrollPane createTablePanel(JTable table) {

        table.setFont(new Font("Arial", Font.PLAIN, 12));
        table.setRowHeight(25);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        return new JScrollPane(table);
    }


    // 4. SEARCH PATIENT
    private void searchPatient() {

        String input = patientIdField.getText().trim();

        if (input.isEmpty()) {

            JOptionPane.showMessageDialog(
                    this,
                    "Please enter a Patient ID.",
                    "Missing Patient ID",
                    JOptionPane.WARNING_MESSAGE
            );

            return;
        }

        int patientId;

        try {
            patientId = Integer.parseInt(input);

            if (patientId <= 0) {
                throw new NumberFormatException();
            }

        } catch (NumberFormatException e) {

            JOptionPane.showMessageDialog(
                    this,
                    "Please enter a valid positive Patient ID.",
                    "Invalid Patient ID",
                    JOptionPane.ERROR_MESSAGE
            );

            return;
        }

        loadPatientHistory(patientId);
    }


    // 5. LOAD COMPLETE PATIENT HISTORY
    private void loadPatientHistory(int patientId) {

        clearAllTables();

        patientDetailsArea.setText("Loading patient information...");

        try {

            Patient patient = historyDAO.getPatientDetails(patientId);

            if (patient == null) {

                patientDetailsArea.setText("Patient not found.");

                JOptionPane.showMessageDialog(
                        this,
                        "No patient found with ID: " + patientId,
                        "Patient Not Found",
                        JOptionPane.INFORMATION_MESSAGE
                );

                return;
            }

            // Display personal details
            patientDetailsArea.setText(
                    "Patient ID: " + patient.getPatientId() +
                            "\nName: " + patient.getName() +
                            "\nAge: " + patient.getAge() +
                            "\nGender: " + patient.getGender() +
                            "\nPhone: " + patient.getPhone() +
                            "\nEmail: " + patient.getEmail() +
                            "\nAddress: " + patient.getAddress()
            );

            // Load all history sections
            loadAppointments(patientId);
            loadMedicalRecords(patientId);
            loadPrescriptions(patientId);
            loadBills(patientId);
            loadPayments(patientId);

        } catch (Exception e) {

            JOptionPane.showMessageDialog(
                    this,
                    "Unable to load patient history: " + e.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );

            e.printStackTrace();
        }
    }


    // 6. LOAD APPOINTMENTS
    private void loadAppointments(int patientId) {

        List<Appointment> appointments =
                historyDAO.getAppointmentsByPatientId(patientId);

        for (Appointment a : appointments) {

            appointmentModel.addRow(new Object[]{

                    a.getAppointmentId(),
                    a.getDoctorId(),
                    a.getDoctorName(),
                    a.getAppointmentType(),
                    a.getAppointmentDate(),
                    a.getAppointmentTime(),
                    a.getTokenNumber(),
                    a.getPriority(),
                    a.getStatus(),
                    a.getReason()
            });
        }
    }


    // 7. LOAD MEDICAL RECORDS
    private void loadMedicalRecords(int patientId) {

        List<MedicalRecord> records =
                historyDAO.getMedicalRecordsByPatientId(patientId);

        for (MedicalRecord r : records) {

            medicalRecordModel.addRow(new Object[]{

                    r.getRecordId(),
                    r.getDoctorId(),
                    r.getAppointmentId(),
                    r.getSymptoms(),
                    r.getDiagnosis(),
                    r.getTreatment(),
                    r.getRecordDate()
            });
        }
    }


    // 8. LOAD PRESCRIPTIONS
    private void loadPrescriptions(int patientId) {

        List<Prescription> prescriptions =
                historyDAO.getPrescriptionsByPatientId(patientId);

        for (Prescription p : prescriptions) {

            prescriptionModel.addRow(new Object[]{

                    p.getPrescriptionId(),
                    p.getRecordId(),
                    p.getMedicineName(),
                    p.getDosage(),
                    p.getFrequency(),
                    p.getDuration(),
                    p.getInstructions()
            });
        }
    }


    // 9. LOAD BILLS
    private void loadBills(int patientId) {

        List<Bill> bills =
                historyDAO.getBillsByPatientId(patientId);

        // Fetch successful payments once and group by bill ID.
        List<Payment> payments =
                historyDAO.getPaymentsByPatientId(patientId);

        Map<Integer, Double> paidAmounts = new HashMap<>();

        for (Payment payment : payments) {

            if ("SUCCESS".equalsIgnoreCase(payment.getPaymentStatus())) {

                paidAmounts.put(
                        payment.getBillId(),
                        paidAmounts.getOrDefault(payment.getBillId(), 0.0)
                                + payment.getAmountPaid()
                );
            }
        }

        for (Bill b : bills) {

            double paid = paidAmounts.getOrDefault(b.getBillId(), 0.0);

            double remaining = Math.max(0.0, b.getTotalAmount() - paid);

            billModel.addRow(new Object[]{

                    b.getBillId(),
                    b.getAppointmentId(),
                    b.getConsultationCharge(),
                    b.getMedicineCharge(),
                    b.getOtherCharge(),
                    b.getTotalAmount(),
                    paid,
                    remaining,
                    b.getPaymentStatus(),
                    b.getBillDate()
            });
        }
    }


    // 10. LOAD PAYMENT TRANSACTIONS
    private void loadPayments(int patientId) {

        List<Payment> payments =
                historyDAO.getPaymentsByPatientId(patientId);

        for (Payment p : payments) {

            paymentModel.addRow(new Object[]{

                    p.getPaymentId(),
                    p.getBillId(),
                    p.getAmountPaid(),
                    p.getPaymentMethod(),
                    p.getTransactionReference(),
                    p.getPaymentStatus(),
                    p.getPaymentDate()
            });
        }
    }


    // 11. CLEAR ALL TABLES BEFORE A NEW SEARCH
    private void clearAllTables() {

        appointmentModel.setRowCount(0);
        medicalRecordModel.setRowCount(0);
        prescriptionModel.setRowCount(0);
        billModel.setRowCount(0);
        paymentModel.setRowCount(0);
    }
}
