package com.healthbridge.ui;

import com.healthbridge.dao.ReportDAO;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.List;
import java.util.concurrent.ExecutionException;

public class DailyReportPanel extends JPanel {
    private static final Color BLUE = new Color(25,45,85);
    private static final Color BG = new Color(245,247,250);
    private static final String[][][] METRICS = {
        {{"total","Total Appointments"},{"completed","Completed Appointments"},{"cancelled","Cancelled Appointments"},{"waiting","Waiting Appointments"},{"inProgress","In-progress Appointments"},{"scheduled","Scheduled Appointments"},{"walkIn","Walk-in Appointments"}},
        {{"uniquePatients","Unique Patients with Appointments"},{"visitedPatients","Unique Patients Visited"}},
        {{"totalBills","Total Bills Generated"},{"totalBilledAmount","Total Billed Amount"},{"revenueCollected","Collected Revenue"},{"pendingAmount","Pending Amount"},{"fullyPaidBills","Fully Paid Bills"},{"partiallyPaidBills","Partially Paid Bills"},{"unpaidBills","Unpaid Bills"}}
    };
    private static final String[] SECTIONS = {"Appointment Statistics","Patient Statistics","Financial Statistics"};
    private final JTextField date = new JTextField(LocalDate.now().toString(),12);
    private final JButton generate = new JButton("Generate Report"), export = new JButton("Export CSV");
    private final JLabel status = new JLabel("Select a date to generate a report.");
    private final Map<String,JLabel> labels = new LinkedHashMap<>();
    private final DefaultTableModel diagnoses = new DefaultTableModel(new String[]{"Diagnosis","Patient Count"},0) {
        public boolean isCellEditable(int r,int c) { return false; }
    };
    private record Diagnosis(String name,int count) {}
    private record Report(LocalDate date, Map<String,String> values,List<Diagnosis> diagnoses) {}
    private Report current;

    public DailyReportPanel() {
        setLayout(new BorderLayout(12,12));
        setBackground(BG);
        setBorder(BorderFactory.createEmptyBorder(25,30,25,30));
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Daily Clinic Reports");
        title.setFont(new Font("Arial",Font.BOLD,28));
        title.setForeground(BLUE);
        header.add(title,BorderLayout.NORTH);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controls.setOpaque(false);
        controls.add(new JLabel("Date (YYYY-MM-DD):"));
        controls.add(date); controls.add(generate);
        header.add(controls,BorderLayout.SOUTH);
        add(header,BorderLayout.NORTH);
        JPanel content = new JPanel();
        content.setBackground(BG);
        content.setLayout(new BoxLayout(content,BoxLayout.Y_AXIS));
        for(int i=0;i<METRICS.length;i++) {
            if(i==2) {
                JTable table = new JTable(diagnoses);
                table.setRowHeight(28);
                JScrollPane pane = new JScrollPane(table);
                pane.setBorder(BorderFactory.createTitledBorder("Medical Statistics - Common Diagnoses"));
                pane.setPreferredSize(new Dimension(400,180));
                pane.setMaximumSize(new Dimension(Integer.MAX_VALUE,200));
                pane.setAlignmentX(Component.LEFT_ALIGNMENT);
                content.add(pane);
                content.add(Box.createVerticalStrut(12));
            }
            JPanel section = new JPanel(new GridLayout(0,2,10,10));
            section.setBackground(BG);
            section.setBorder(BorderFactory.createTitledBorder(SECTIONS[i]));
            for(String[] metric: METRICS[i]) {
                JPanel card = new JPanel(new BorderLayout(4,8));
                card.setBackground(Color.WHITE);
                card.setBorder(BorderFactory.createEmptyBorder(12,12,12,12));
                JLabel value = new JLabel("—");
                value.setFont(new Font("Arial",Font.BOLD,22)); value.setForeground(BLUE);
                card.add(new JLabel(metric[1]),BorderLayout.NORTH);
                card.add(value,BorderLayout.CENTER);
                labels.put(metric[0],value); section.add(card);
            }
            section.setAlignmentX(Component.LEFT_ALIGNMENT);
            section.setMaximumSize(new Dimension(Integer.MAX_VALUE,section.getPreferredSize().height));
            content.add(section); content.add(Box.createVerticalStrut(12));
        }
        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null); scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll,BorderLayout.CENTER);
        JPanel footer = new JPanel(new BorderLayout()); footer.setOpaque(false);
        footer.add(status,BorderLayout.CENTER); footer.add(export,BorderLayout.EAST);
        add(footer,BorderLayout.SOUTH);
        for(JButton button: new JButton[]{generate,export}) {
            button.setBackground(BLUE); button.setForeground(Color.WHITE); button.setFocusPainted(false);
        }
        export.setEnabled(false);
        generate.addActionListener(e -> generateReport());
        date.addActionListener(e -> { if(generate.isEnabled()) generateReport(); });
        export.addActionListener(e -> exportReport());
    }

    private static boolean money(String key) {
        return key.equals("totalBilledAmount") || key.equals("revenueCollected") || key.equals("pendingAmount");
    }
    private Report load(LocalDate selected) throws Exception {
        ReportDAO dao = new ReportDAO();
        Map<String,Object> raw = new LinkedHashMap<>();
        raw.putAll(dao.getAppointmentStatistics(selected));
        raw.putAll(dao.getPatientStatistics(selected));
        raw.putAll(dao.getFinancialStatistics(selected));
        raw.put("diagnoses", dao.getDiagnosisStatistics(selected));
        Map<String,String> values = new LinkedHashMap<>();
        for(String[][] section: METRICS) for(String[] metric: section) {
            String key=metric[0]; Object v=raw.get(key);
            if(money(key)) {
                if(!(v instanceof Double amount) || !Double.isFinite(amount)) throw new IllegalStateException("Invalid value: "+key);
                values.put(key,String.format(Locale.ROOT,"%.2f",amount));
            } else {
                if(!(v instanceof Number count) || !Double.isFinite(count.doubleValue()) || count.doubleValue()<0 || count.doubleValue()!=Math.rint(count.doubleValue()) || count.doubleValue()>Integer.MAX_VALUE) throw new IllegalStateException("Invalid count: "+key);
                values.put(key,Integer.toString(count.intValue()));
            }
        }
        if(!(raw.get("diagnoses") instanceof List<?> rows)) throw new IllegalStateException("Invalid diagnoses list");
        List<Diagnosis> result=new ArrayList<>();
        for(Object item:rows) {
            if(!(item instanceof Map<?,?> row) || !(row.get("diagnosis") instanceof String name) || !(row.get("patientCount") instanceof Integer count) || count<0) throw new IllegalStateException("Invalid diagnosis record");
            result.add(new Diagnosis(name,count));
        }
        return new Report(selected,Map.copyOf(values),List.copyOf(result));
    }
    private void busy(boolean busy) {
        generate.setEnabled(!busy); date.setEnabled(!busy); export.setEnabled(!busy && current!=null);
    }
    private void generateReport() {
        LocalDate selected;
        try { selected=LocalDate.parse(date.getText().trim()); }
        catch(DateTimeParseException e) { JOptionPane.showMessageDialog(this,"Enter a valid date (YYYY-MM-DD).","Invalid Date",JOptionPane.WARNING_MESSAGE); return; }
        current=null; labels.values().forEach(l -> l.setText("—")); diagnoses.setRowCount(0);
        busy(true); status.setText("Generating report...");
        new SwingWorker<Report,Void>() {
            protected Report doInBackground() throws Exception { return load(selected); }
            protected void done() {
                try {
                    Report report=get();
                    labels.forEach((key,label) -> label.setText((money(key)?"₹":"")+report.values().get(key)));
                    for(Diagnosis d:report.diagnoses()) diagnoses.addRow(new Object[]{d.name(),d.count()});
                    current=report; status.setText("Report generated for "+report.date());
                } catch(InterruptedException e) { Thread.currentThread().interrupt(); error("Report interrupted",e); }
                catch(ExecutionException e) { error("Report generation failed",e.getCause()); }
                finally { busy(false); }
            }
        }.execute();
    }
    private void error(String message,Throwable cause) {
        status.setText(message);
        JOptionPane.showMessageDialog(this,message+": "+cause.getMessage(),"Report Error",JOptionPane.ERROR_MESSAGE);
    }
    private void exportReport() {
        if(current==null) return;
        Report report=current;
        JFileChooser chooser=new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("CSV files","csv"));
        chooser.setSelectedFile(new File("HealthBridge_Report_"+report.date()+".csv"));
        if(chooser.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION) return;
        Path path=chooser.getSelectedFile().toPath();
        if(!path.toString().toLowerCase(Locale.ROOT).endsWith(".csv")) path=Path.of(path+".csv");
        if(Files.exists(path) && JOptionPane.showConfirmDialog(this,"Replace existing file?","Confirm",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION) return;
        Path destination=path;
        busy(true); status.setText("Exporting report...");
        new SwingWorker<Void,Void>() {
            protected Void doInBackground() throws IOException { writeCsv(destination,report); return null; }
            protected void done() {
                try { get(); status.setText("Exported report for "+report.date()); JOptionPane.showMessageDialog(DailyReportPanel.this,"Saved to "+destination); }
                catch(InterruptedException e) { Thread.currentThread().interrupt(); error("Export interrupted",e); }
                catch(ExecutionException e) { error("Export failed",e.getCause()); }
                finally { busy(false); }
            }
        }.execute();
    }
    private static void writeCsv(Path path,Report report) throws IOException {
        try(BufferedWriter writer=Files.newBufferedWriter(path,StandardCharsets.UTF_8)) {
            writer.write('\uFEFF');
            row(writer,"Report Date","Section","Metric","Value");
            for(int i=0;i<METRICS.length;i++) {
                if(i==2) {
                    for(Diagnosis d:report.diagnoses()) row(writer,report.date().toString(),"Medical Statistics",safeText(d.name()),Integer.toString(d.count()));
                    if(report.diagnoses().isEmpty()) row(writer,report.date().toString(),"Medical Statistics","No diagnoses recorded","0");
                }
                for(String[] metric:METRICS[i]) row(writer,report.date().toString(),SECTIONS[i],metric[1],report.values().get(metric[0]));
            }
        }
    }
    private static String safeText(String s) {
        String t=s.stripLeading();
        if(s.startsWith("\t") || s.startsWith("\r") || s.startsWith("\n") || (!t.isEmpty() && "=+-@".indexOf(t.charAt(0))>=0)) return "'"+s;
        return s;
    }
    private static void row(BufferedWriter writer,String... cells) throws IOException {
        for(int i=0;i<cells.length;i++) {
            if(i>0) writer.write(',');
            writer.write('"'+cells[i].replace("\"","\"\"")+'"');
        }
        writer.write("\r\n");
    }
}
