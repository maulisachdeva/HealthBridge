package com.healthbridge;

public class ReportDAOCheck {
    package com.healthbridge;

import com.healthbridge.dao.ReportDAO;

import java.sql.SQLException;
import java.time.LocalDate;

/** Temporary test runner (only reads data). Do not commit. */
public class ReportDAOCheck {

    public static void main(String[] args) throws SQLException {

        // Program argument: a date such as 2026-12-14. No argument means today.
        LocalDate date = args.length > 0 ? LocalDate.parse(args[0]) : LocalDate.now();
        ReportDAO dao = new ReportDAO();

        System.out.println("Report for " + date);
        System.out.println("Appointments: " + dao.getAppointmentStatistics(date));
        System.out.println("Patients:     " + dao.getPatientStatistics(date));
        System.out.println("Financial:    " + dao.getFinancialStatistics(date));
        System.out.println("Diagnoses:    " + dao.getDiagnosisStatistics(date));
    }
}
}
