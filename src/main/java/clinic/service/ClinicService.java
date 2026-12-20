package clinic.service;

import clinic.model.Appointment;
import clinic.model.AppointmentConflictException;
import clinic.model.AppointmentDateTimeComparator;
import clinic.model.AppointmentStatus;
import clinic.model.Department;
import clinic.model.Doctor;
import clinic.model.ILoginable;
import clinic.model.Patient;
import clinic.model.Receptionist;
import clinic.model.Staff;
import clinic.storage.CsvStorage;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ClinicService {
    public static final LocalTime WORK_START = LocalTime.of(9, 0);
    public static final LocalTime WORK_END = LocalTime.of(17, 0);
    public static final LocalTime LAST_SLOT = LocalTime.of(16, 30);
    public static final LocalTime LUNCH_START = LocalTime.of(12, 0);
    public static final LocalTime LUNCH_END = LocalTime.of(13, 0);
    public static final int SLOTS_PER_DAY = 14;

    private static final List<LocalTime> DAILY_SLOTS = buildDailySlots();
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final CsvStorage storage;
    private final List<Doctor> doctors;
    private final List<Receptionist> receptionists;
    private final List<Patient> patients;
    private final List<Appointment> appointments;

    public ClinicService(CsvStorage storage) {
        this.storage = storage;
        this.doctors = new ArrayList<>();
        this.receptionists = new ArrayList<>();
        this.patients = new ArrayList<>();
        this.appointments = new ArrayList<>();
        loadAllData();
    }

    private static List<LocalTime> buildDailySlots() {
        List<LocalTime> slots = new ArrayList<>(SLOTS_PER_DAY);
        LocalTime t = WORK_START;
        while (!t.isAfter(LAST_SLOT)) {
            if (t.isBefore(LUNCH_START) || !t.isBefore(LUNCH_END)) {
                slots.add(t);
            }
            t = t.plusMinutes(30);
        }
        return Collections.unmodifiableList(slots);
    }

    public static List<LocalTime> getDailySlots() {
        return DAILY_SLOTS;
    }

    public final void loadAllData() {
        doctors.clear();
        receptionists.clear();
        patients.clear();
        appointments.clear();
        try {
            doctors.addAll(storage.loadDoctors());
            receptionists.addAll(storage.loadReceptionists());
            patients.addAll(storage.loadPatients());
            appointments.addAll(storage.loadAppointments(patients, doctors));

            // Ensure a default admin account exists on first launch if no receptionists are stored
            if (receptionists.isEmpty()) {
                Receptionist defaultAdmin = new Receptionist(
                        "R001", "Default", "Admin", "0500-000-0000", "admin", "admin");
                receptionists.add(defaultAdmin);
                storage.saveReceptionists(receptionists);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load clinic data: " + e.getMessage(), e);
        }
    }

    public Staff authenticate(String username, String password) {
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            return null;
        }
        for (Staff staff : getAllStaff()) {
            ILoginable loginable = staff;
            if (loginable.login(username, password)) {
                return staff;
            }
        }
        return null;
    }

    public void logout(ILoginable user) {
        if (user != null) {
            user.logout();
        }
    }

    public List<Staff> getAllStaff() {
        List<Staff> all = new ArrayList<>(doctors.size() + receptionists.size());
        all.addAll(receptionists);
        all.addAll(doctors);
        return all;
    }

    public List<Doctor> getDoctors() {
        return new ArrayList<>(doctors);
    }

    public List<Doctor> getDoctorsByDepartment(Department department) {
        if (department == null) {
            return getDoctors();
        }
        List<Doctor> filtered = new ArrayList<>();
        for (Doctor d : doctors) {
            if (d.getDepartment() == department) {
                filtered.add(d);
            }
        }
        return filtered;
    }

    public List<Receptionist> getReceptionists() {
        return new ArrayList<>(receptionists);
    }

    public List<Patient> getSortedPatients() {
        List<Patient> sorted = new ArrayList<>(patients);
        Collections.sort(sorted);
        return sorted;
    }

    public List<Patient> searchPatients(String query) {
        List<Patient> sorted = getSortedPatients();
        if (query == null || query.trim().isEmpty()) {
            return sorted;
        }
        String term = query.trim().toLowerCase(Locale.ROOT);
        List<Patient> result = new ArrayList<>();
        for (Patient p : sorted) {
            if (p.getName().toLowerCase(Locale.ROOT).contains(term)
                    || p.getSurname().toLowerCase(Locale.ROOT).contains(term)
                    || p.getFullName().toLowerCase(Locale.ROOT).contains(term)
                    || p.getNationalId().contains(term)) {
                result.add(p);
            }
        }
        return result;
    }

    public List<Appointment> getAllAppointments() {
        return new ArrayList<>(appointments);
    }

    public LocalDate getWeekStart(LocalDate anyDate) {
        LocalDate base = anyDate == null ? LocalDate.now() : anyDate;
        return base.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    public List<LocalDate> getWeekDays(LocalDate anyDate) {
        LocalDate monday = getWeekStart(anyDate);
        List<LocalDate> days = new ArrayList<>(5);
        for (int i = 0; i < 5; i++) {
            days.add(monday.plusDays(i));
        }
        return days;
    }

    public int getBookedSlotCount(Doctor doctor, LocalDate date) {
        int count = 0;
        for (Appointment a : appointments) {
            if (a.occupiesSlot()
                    && a.getDoctor().getId().equals(doctor.getId())
                    && a.getDate().equals(date)) {
                count++;
            }
        }
        return count;
    }

    public Appointment getActiveAppointmentAt(Doctor doctor, LocalDate date, LocalTime startTime) {
        for (Appointment a : appointments) {
            if (a.occupiesSlot()
                    && a.getDoctor().getId().equals(doctor.getId())
                    && a.getDate().equals(date)
                    && a.getStartTime().equals(startTime)) {
                return a;
            }
        }
        return null;
    }

    public List<Appointment> getPatientHistory(Patient patient) {
        List<Appointment> history = new ArrayList<>();
        if (patient == null) {
            return history;
        }
        for (Appointment a : appointments) {
            if (a.getPatient().getId().equals(patient.getId())) {
                history.add(a);
            }
        }
        history.sort(new AppointmentDateTimeComparator().reversed());
        return history;
    }

    public List<Appointment> getAppointmentsForWeek(LocalDate anyDate, Comparator<Appointment> comparator) {
        LocalDate monday = getWeekStart(anyDate);
        LocalDate friday = monday.plusDays(4);
        List<Appointment> weekList = new ArrayList<>();
        for (Appointment a : appointments) {
            if (!a.getDate().isBefore(monday) && !a.getDate().isAfter(friday)) {
                weekList.add(a);
            }
        }
        if (comparator != null) {
            weekList.sort(comparator);
        }
        return weekList;
    }

    public List<Appointment> getTodayReminders(Staff staff) {
        LocalDate today = LocalDate.now();
        List<Appointment> list = new ArrayList<>();
        if (staff == null) {
            return list;
        }
        for (Appointment a : appointments) {
            if (a.getDate().equals(today)
                    && a.occupiesSlot()
                    && staff.isRelevantForTodayReminder(a)) {
                list.add(a);
            }
        }
        list.sort(new AppointmentDateTimeComparator());
        return list;
    }

    public Map<Department, Integer> getWeeklyDepartmentCounts(LocalDate anyDate) {
        Map<Department, Integer> counts = new EnumMap<>(Department.class);
        for (Department d : Department.values()) {
            counts.put(d, 0);
        }
        List<Appointment> weekAppointments = getAppointmentsForWeek(anyDate, null);
        for (Appointment a : weekAppointments) {
            if (a.occupiesSlot()) {
                Department dept = a.getDoctor().getDepartment();
                counts.put(dept, counts.get(dept) + 1);
            }
        }
        return counts;
    }

    public Doctor addDoctor(String name, String surname, String phone, Department department,
                            String username, String password) {
        validateRequired(name, "Name");
        validateRequired(surname, "Surname");
        validatePhone(phone);
        if (department == null) {
            throw new IllegalArgumentException("Department must be selected.");
        }
        validateRequired(username, "Username");
        validateRequired(password, "Password");
        validateUniqueUsername(username, null);

        String id = nextId("D", doctors);
        Doctor doctor = new Doctor(id, name.trim(), surname.trim(), phone.trim(),
                department, username.trim(), password);
        doctors.add(doctor);
        saveDoctors();
        return doctor;
    }

    public void updateDoctor(Doctor doctor, String name, String surname, String phone,
                             Department department, String username, String password) {
        if (doctor == null) {
            throw new IllegalArgumentException("Doctor cannot be null.");
        }
        validateRequired(name, "Name");
        validateRequired(surname, "Surname");
        validatePhone(phone);
        if (department == null) {
            throw new IllegalArgumentException("Department must be selected.");
        }
        validateRequired(username, "Username");
        validateRequired(password, "Password");
        validateUniqueUsername(username, doctor.getId());

        doctor.setName(name.trim());
        doctor.setSurname(surname.trim());
        doctor.setPhone(phone.trim());
        doctor.setDepartment(department);
        doctor.setUsername(username.trim());
        doctor.setPassword(password);
        saveDoctors();
    }

    public Receptionist addReceptionist(String name, String surname, String phone,
                                        String username, String password) {
        validateRequired(name, "Name");
        validateRequired(surname, "Surname");
        validatePhone(phone);
        validateRequired(username, "Username");
        validateRequired(password, "Password");
        validateUniqueUsername(username, null);

        String id = nextId("R", receptionists);
        Receptionist rec = new Receptionist(id, name.trim(), surname.trim(), phone.trim(),
                username.trim(), password);
        receptionists.add(rec);
        saveReceptionists();
        return rec;
    }

    public void updateReceptionist(Receptionist receptionist, String name, String surname, String phone,
                                   String username, String password) {
        if (receptionist == null) {
            throw new IllegalArgumentException("Receptionist cannot be null.");
        }
        validateRequired(name, "Name");
        validateRequired(surname, "Surname");
        validatePhone(phone);
        validateRequired(username, "Username");
        validateRequired(password, "Password");
        validateUniqueUsername(username, receptionist.getId());

        receptionist.setName(name.trim());
        receptionist.setSurname(surname.trim());
        receptionist.setPhone(phone.trim());
        receptionist.setUsername(username.trim());
        receptionist.setPassword(password);
        saveReceptionists();
    }

    public Patient addPatient(String nationalId, String name, String surname,
                              LocalDate birthDate, String phone) {
        validateNationalId(nationalId);
        validateRequired(name, "Name");
        validateRequired(surname, "Surname");
        validateBirthDate(birthDate);
        validatePhone(phone);
        validateUniqueNationalId(nationalId, null);

        String id = nextId("P", patients);
        Patient patient = new Patient(id, nationalId.trim(), name.trim(), surname.trim(),
                birthDate, phone.trim());
        patients.add(patient);
        savePatients();
        return patient;
    }

    public void updatePatient(Patient patient, String nationalId, String name, String surname,
                              LocalDate birthDate, String phone) {
        if (patient == null) {
            throw new IllegalArgumentException("Patient cannot be null.");
        }
        validateNationalId(nationalId);
        validateRequired(name, "Name");
        validateRequired(surname, "Surname");
        validateBirthDate(birthDate);
        validatePhone(phone);
        validateUniqueNationalId(nationalId, patient.getId());

        patient.setNationalId(nationalId.trim());
        patient.setName(name.trim());
        patient.setSurname(surname.trim());
        patient.setBirthDate(birthDate);
        patient.setPhone(phone.trim());
        savePatients();
    }

    public void deletePatient(Patient patient, Staff actor) {
        if (patient == null) {
            throw new IllegalArgumentException("No patient selected.");
        }
        if (actor == null || !actor.canManagePatients()) {
            throw new IllegalArgumentException("You do not have permission to delete patients.");
        }
        appointments.removeIf(a -> a.getPatient().getId().equals(patient.getId()));
        patients.removeIf(p -> p.getId().equals(patient.getId()));
        saveAppointments();
        savePatients();
    }

    public Appointment bookAppointment(Patient patient, Doctor doctor, LocalDate date,
                                       LocalTime startTime, String notes) throws AppointmentConflictException {
        validateBookingRules(patient, doctor, date, startTime, null, true);

        String id = nextAppointmentId();
        Appointment appt = new Appointment(
                id, patient, doctor, date, startTime, AppointmentStatus.SCHEDULED,
                notes == null ? "" : notes.trim()
        );
        appointments.add(appt);
        saveAppointments();
        return appt;
    }

    public void updateAppointment(Appointment existing, Patient patient, Doctor doctor,
                                  LocalDate date, LocalTime startTime,
                                  AppointmentStatus status, String notes) throws AppointmentConflictException {
        if (existing == null) {
            throw new AppointmentConflictException("No appointment selected.");
        }
        if (status == null) {
            throw new AppointmentConflictException("Appointment status must be selected.");
        }

        if (patient == null || doctor == null || date == null || startTime == null) {
            throw new AppointmentConflictException("Doctor, patient, date, and start time are all required.");
        }

        boolean scheduleChanged = !existing.getDate().equals(date)
                || !existing.getStartTime().equals(startTime)
                || !existing.getDoctor().getId().equals(doctor.getId())
                || !existing.getPatient().getId().equals(patient.getId());

        // Only enforce conflict/time rules when occupying a slot (non-cancelled)
        if (status != AppointmentStatus.CANCELLED) {
            boolean checkPast = scheduleChanged;
            validateBookingRules(patient, doctor, date, startTime, existing.getId(), checkPast);
        }

        existing.setPatient(patient);
        existing.setDoctor(doctor);
        existing.setDate(date);
        existing.setStartTime(startTime);
        existing.setStatus(status);
        existing.setNotes(notes == null ? "" : notes.trim());
        saveAppointments();
    }

    public void changeAppointmentStatus(Appointment appointment, AppointmentStatus newStatus, Staff actor)
            throws AppointmentConflictException {
        if (appointment == null || newStatus == null) {
            throw new AppointmentConflictException("Appointment and status are required.");
        }
        if (actor == null || !actor.canChangeStatus(appointment, newStatus)) {
            throw new AppointmentConflictException("You do not have permission to change this appointment to "
                    + newStatus.getDisplayName() + ".");
        }
        // Re-opening a cancelled appointment must not collide with an already booked slot
        if (appointment.getStatus() == AppointmentStatus.CANCELLED && newStatus != AppointmentStatus.CANCELLED) {
            validateBookingRules(appointment.getPatient(), appointment.getDoctor(),
                    appointment.getDate(), appointment.getStartTime(), appointment.getId(), false);
        }
        appointment.setStatus(newStatus);
        saveAppointments();
    }

    public void cancelAppointment(Appointment appointment, Staff actor) throws AppointmentConflictException {
        if (appointment == null) {
            throw new AppointmentConflictException("No appointment selected.");
        }
        if (actor == null || !actor.canCancelAppointments()) {
            throw new AppointmentConflictException("You do not have permission to cancel appointments.");
        }
        appointment.setStatus(AppointmentStatus.CANCELLED);
        saveAppointments();
    }

    public void validateBookingRules(Patient patient, Doctor doctor, LocalDate date,
                                     LocalTime startTime, String excludeAppointmentId,
                                     boolean checkPast) throws AppointmentConflictException {
        if (patient == null) {
            throw new AppointmentConflictException("Please select a patient.");
        }
        if (doctor == null) {
            throw new AppointmentConflictException("Please select a doctor.");
        }
        if (date == null) {
            throw new AppointmentConflictException("Please select an appointment date.");
        }
        if (startTime == null) {
            throw new AppointmentConflictException("Please enter a valid start time (HH:mm).");
        }

        DayOfWeek dow = date.getDayOfWeek();
        if (dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY) {
            throw new AppointmentConflictException(
                    "Appointments cannot be booked on weekends. Clinic is open Monday to Friday.");
        }

        if (startTime.getSecond() != 0 || startTime.getNano() != 0
                || (startTime.getMinute() != 0 && startTime.getMinute() != 30)) {
            throw new AppointmentConflictException(
                    "Appointment time must be on a 30-minute boundary (e.g., 09:00, 09:30, 10:00).");
        }

        if (!startTime.isBefore(LUNCH_START) && startTime.isBefore(LUNCH_END)) {
            throw new AppointmentConflictException(
                    "Appointments cannot be booked during the lunch break (12:00 - 13:00).");
        }

        if (startTime.isBefore(WORK_START) || startTime.isAfter(LAST_SLOT)) {
            throw new AppointmentConflictException(
                    "Appointment time is outside clinic working hours (09:00 - 17:00, last slot at 16:30).");
        }

        if (checkPast && LocalDateTime.of(date, startTime).isBefore(LocalDateTime.now())) {
            throw new AppointmentConflictException("Cannot book an appointment in the past.");
        }

        for (Appointment existing : appointments) {
            if (!existing.occupiesSlot()) {
                continue;
            }
            if (excludeAppointmentId != null && excludeAppointmentId.equals(existing.getId())) {
                continue;
            }
            if (existing.getDate().equals(date) && existing.getStartTime().equals(startTime)) {
                if (existing.getDoctor().getId().equals(doctor.getId())) {
                    throw new AppointmentConflictException(
                            doctor.toString() + " already has an appointment on " + date
                                    + " at " + startTime.format(TIME_FMT) + ".");
                }
                if (existing.getPatient().getId().equals(patient.getId())) {
                    throw new AppointmentConflictException(
                            "Patient " + patient.getFullName() + " already has an appointment on "
                                    + date + " at " + startTime.format(TIME_FMT)
                                    + " with " + existing.getDoctor().toString() + ".");
                }
            }
        }
    }

    public void exportDoctorDailySchedule(Doctor doctor, LocalDate date, Path outputFile) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(outputFile, StandardCharsets.UTF_8)) {
            writer.write("============================================================");
            writer.newLine();
            writer.write("              CLINIC DAILY SCHEDULE");
            writer.newLine();
            writer.write("============================================================");
            writer.newLine();
            writer.write("Doctor     : Dr. " + doctor.getFullName());
            writer.newLine();
            writer.write("Department : " + doctor.getDepartment().getDisplayName());
            writer.newLine();
            writer.write("Date       : " + date + " (" + date.getDayOfWeek() + ")");
            writer.newLine();
            writer.write("Booked     : " + getBookedSlotCount(doctor, date) + " / " + SLOTS_PER_DAY);
            writer.newLine();
            writer.write("------------------------------------------------------------");
            writer.newLine();
            writer.write(String.format("%-13s %-24s %-12s %s", "TIME", "PATIENT", "STATUS", "NOTES"));
            writer.newLine();
            writer.write("------------------------------------------------------------");
            writer.newLine();

            for (LocalTime slot : DAILY_SLOTS) {
                if (slot.equals(LUNCH_END)) {
                    writer.write("12:00 - 13:00  [LUNCH BREAK]");
                    writer.newLine();
                }
                String timeRange = slot.format(TIME_FMT) + "-" + slot.plusMinutes(30).format(TIME_FMT);
                Appointment appt = getActiveAppointmentAt(doctor, date, slot);
                if (appt == null) {
                    writer.write(String.format("%-13s %-24s %-12s", timeRange, "Free", "-"));
                } else {
                    writer.write(String.format("%-13s %-24s %-12s %s",
                            timeRange,
                            appt.getPatient().getFullName(),
                            appt.getStatus().getDisplayName(),
                            appt.getNotes()));
                }
                writer.newLine();
            }
            writer.write("============================================================");
            writer.newLine();
        }
    }

    private void validateRequired(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be empty.");
        }
    }

    private void validateNationalId(String nationalId) {
        if (nationalId == null || !nationalId.trim().matches("\\d{11}")) {
            throw new IllegalArgumentException("National ID number must be exactly 11 digits.");
        }
    }

    private void validateBirthDate(LocalDate birthDate) {
        if (birthDate == null) {
            throw new IllegalArgumentException("Birth date is required.");
        }
        if (birthDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Birth date cannot be in the future.");
        }
    }

    private void validatePhone(String phone) {
        if (phone == null || phone.trim().isEmpty()) {
            throw new IllegalArgumentException("Phone number cannot be empty.");
        }
        String trimmed = phone.trim();
        if (!trimmed.matches("[0-9+\\-()\\s]+")) {
            throw new IllegalArgumentException("Phone number contains invalid characters.");
        }
        String digitsOnly = trimmed.replaceAll("\\D", "");
        if (digitsOnly.length() < 10 || digitsOnly.length() > 15) {
            throw new IllegalArgumentException("Phone number must contain between 10 and 15 digits.");
        }
    }

    private void validateUniqueUsername(String username, String excludeStaffId) {
        String normalized = username.trim();
        for (Staff s : getAllStaff()) {
            if (excludeStaffId != null && excludeStaffId.equals(s.getId())) {
                continue;
            }
            if (s.getUsername().equalsIgnoreCase(normalized)) {
                throw new IllegalArgumentException("Username '" + normalized + "' is already in use.");
            }
        }
    }

    private void validateUniqueNationalId(String nationalId, String excludePatientId) {
        String normalized = nationalId.trim();
        for (Patient p : patients) {
            if (excludePatientId != null && excludePatientId.equals(p.getId())) {
                continue;
            }
            if (p.getNationalId().equals(normalized)) {
                throw new IllegalArgumentException("A patient with National ID '" + normalized + "' already exists.");
            }
        }
    }

    private String nextId(String prefix, List<? extends clinic.model.Person> list) {
        int max = 0;
        for (clinic.model.Person p : list) {
            String id = p.getId();
            if (id != null && id.startsWith(prefix)) {
                try {
                    int n = Integer.parseInt(id.substring(prefix.length()));
                    if (n > max) {
                        max = n;
                    }
                } catch (NumberFormatException ignored) {
                    // ignore non-numeric suffixes
                }
            }
        }
        return String.format("%s%03d", prefix, max + 1);
    }

    private String nextAppointmentId() {
        int max = 0;
        for (Appointment a : appointments) {
            String id = a.getId();
            if (id != null && id.startsWith("A")) {
                try {
                    int n = Integer.parseInt(id.substring(1));
                    if (n > max) {
                        max = n;
                    }
                } catch (NumberFormatException ignored) {
                    // ignore non-numeric suffixes
                }
            }
        }
        return String.format("A%03d", max + 1);
    }

    private void saveDoctors() {
        try {
            storage.saveDoctors(doctors);
        } catch (IOException e) {
            throw new IllegalStateException("Could not save doctors: " + e.getMessage(), e);
        }
    }

    private void saveReceptionists() {
        try {
            storage.saveReceptionists(receptionists);
        } catch (IOException e) {
            throw new IllegalStateException("Could not save receptionists: " + e.getMessage(), e);
        }
    }

    private void savePatients() {
        try {
            storage.savePatients(patients);
        } catch (IOException e) {
            throw new IllegalStateException("Could not save patients: " + e.getMessage(), e);
        }
    }

    private void saveAppointments() {
        try {
            storage.saveAppointments(appointments);
        } catch (IOException e) {
            throw new IllegalStateException("Could not save appointments: " + e.getMessage(), e);
        }
    }
}
