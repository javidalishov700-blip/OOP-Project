package clinic.storage;

import clinic.model.Appointment;
import clinic.model.AppointmentStatus;
import clinic.model.Department;
import clinic.model.Doctor;
import clinic.model.Patient;
import clinic.model.Receptionist;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CsvStorage {
    private static final String DOCTORS_FILE = "doctors.csv";
    private static final String RECEPTIONISTS_FILE = "receptionists.csv";
    private static final String PATIENTS_FILE = "patients.csv";
    private static final String APPOINTMENTS_FILE = "appointments.csv";

    private final Path dataDir;

    public CsvStorage(Path dataDir) {
        this.dataDir = dataDir;
    }

    public Path getDataDir() {
        return dataDir;
    }

    public List<Doctor> loadDoctors() throws IOException {
        List<Doctor> doctors = new ArrayList<>();
        Path file = dataDir.resolve(DOCTORS_FILE);
        if (!Files.exists(file)) {
            return doctors;
        }
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line = reader.readLine(); // skip header
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                List<String> cols = parseCsvLine(line);
                if (cols.size() < 7) {
                    continue;
                }
                Doctor doctor = new Doctor(
                        cols.get(0),
                        cols.get(1),
                        cols.get(2),
                        cols.get(3),
                        Department.valueOf(cols.get(4)),
                        cols.get(5),
                        cols.get(6)
                );
                doctors.add(doctor);
            }
        }
        return doctors;
    }

    public void saveDoctors(List<Doctor> doctors) throws IOException {
        ensureDirectoryExists();
        Path file = dataDir.resolve(DOCTORS_FILE);
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writer.write("id,name,surname,phone,department,username,password");
            writer.newLine();
            for (Doctor d : doctors) {
                writer.write(toCsvRow(
                        d.getId(),
                        d.getName(),
                        d.getSurname(),
                        d.getPhone(),
                        d.getDepartment().name(),
                        d.getUsername(),
                        d.getPassword()
                ));
                writer.newLine();
            }
        }
    }

    public List<Receptionist> loadReceptionists() throws IOException {
        List<Receptionist> receptionists = new ArrayList<>();
        Path file = dataDir.resolve(RECEPTIONISTS_FILE);
        if (!Files.exists(file)) {
            return receptionists;
        }
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line = reader.readLine(); // skip header
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                List<String> cols = parseCsvLine(line);
                if (cols.size() < 6) {
                    continue;
                }
                Receptionist rec = new Receptionist(
                        cols.get(0),
                        cols.get(1),
                        cols.get(2),
                        cols.get(3),
                        cols.get(4),
                        cols.get(5)
                );
                receptionists.add(rec);
            }
        }
        return receptionists;
    }

    public void saveReceptionists(List<Receptionist> receptionists) throws IOException {
        ensureDirectoryExists();
        Path file = dataDir.resolve(RECEPTIONISTS_FILE);
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writer.write("id,name,surname,phone,username,password");
            writer.newLine();
            for (Receptionist r : receptionists) {
                writer.write(toCsvRow(
                        r.getId(),
                        r.getName(),
                        r.getSurname(),
                        r.getPhone(),
                        r.getUsername(),
                        r.getPassword()
                ));
                writer.newLine();
            }
        }
    }

    public List<Patient> loadPatients() throws IOException {
        List<Patient> patients = new ArrayList<>();
        Path file = dataDir.resolve(PATIENTS_FILE);
        if (!Files.exists(file)) {
            return patients;
        }
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line = reader.readLine(); // skip header
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                List<String> cols = parseCsvLine(line);
                if (cols.size() < 6) {
                    continue;
                }
                Patient patient = new Patient(
                        cols.get(0),
                        cols.get(1),
                        cols.get(2),
                        cols.get(3),
                        LocalDate.parse(cols.get(4)),
                        cols.get(5)
                );
                patients.add(patient);
            }
        }
        return patients;
    }

    public void savePatients(List<Patient> patients) throws IOException {
        ensureDirectoryExists();
        Path file = dataDir.resolve(PATIENTS_FILE);
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writer.write("id,nationalId,name,surname,birthDate,phone");
            writer.newLine();
            for (Patient p : patients) {
                writer.write(toCsvRow(
                        p.getId(),
                        p.getNationalId(),
                        p.getName(),
                        p.getSurname(),
                        p.getBirthDate().toString(),
                        p.getPhone()
                ));
                writer.newLine();
            }
        }
    }

    public List<Appointment> loadAppointments(List<Patient> patients, List<Doctor> doctors) throws IOException {
        List<Appointment> appointments = new ArrayList<>();
        Path file = dataDir.resolve(APPOINTMENTS_FILE);
        if (!Files.exists(file)) {
            return appointments;
        }

        Map<String, Patient> patientMap = new HashMap<>();
        for (Patient p : patients) {
            patientMap.put(p.getId(), p);
        }
        Map<String, Doctor> doctorMap = new HashMap<>();
        for (Doctor d : doctors) {
            doctorMap.put(d.getId(), d);
        }

        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line = reader.readLine(); // skip header
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                List<String> cols = parseCsvLine(line);
                if (cols.size() < 6) {
                    continue;
                }
                Patient patient = patientMap.get(cols.get(1));
                Doctor doctor = doctorMap.get(cols.get(2));
                if (patient == null || doctor == null) {
                    continue;
                }
                String notes = cols.size() >= 7 ? cols.get(6) : "";
                Appointment appt = new Appointment(
                        cols.get(0),
                        patient,
                        doctor,
                        LocalDate.parse(cols.get(3)),
                        LocalTime.parse(cols.get(4)),
                        AppointmentStatus.valueOf(cols.get(5)),
                        notes
                );
                appointments.add(appt);
            }
        }
        return appointments;
    }

    public void saveAppointments(List<Appointment> appointments) throws IOException {
        ensureDirectoryExists();
        Path file = dataDir.resolve(APPOINTMENTS_FILE);
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writer.write("id,patientId,doctorId,date,startTime,status,notes");
            writer.newLine();
            for (Appointment a : appointments) {
                writer.write(toCsvRow(
                        a.getId(),
                        a.getPatient().getId(),
                        a.getDoctor().getId(),
                        a.getDate().toString(),
                        a.getStartTime().toString(),
                        a.getStatus().name(),
                        a.getNotes()
                ));
                writer.newLine();
            }
        }
    }

    private void ensureDirectoryExists() throws IOException {
        if (!Files.exists(dataDir)) {
            Files.createDirectories(dataDir);
        }
    }

    private String toCsvRow(String... values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escapeField(values[i]));
        }
        return sb.toString();
    }

    private String escapeField(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.contains(",") || value.contains("\"")
                || value.contains("\n") || value.contains("\r");
        if (!needsQuotes) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    // Handles quoted CSV values containing commas or escaped quotes
    private List<String> parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else {
                if (c == '"') {
                    inQuotes = true;
                } else if (c == ',') {
                    fields.add(current.toString());
                    current.setLength(0);
                } else {
                    current.append(c);
                }
            }
        }
        fields.add(current.toString());
        return fields;
    }
}
