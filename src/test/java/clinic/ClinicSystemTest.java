package clinic;

import clinic.model.Appointment;
import clinic.model.AppointmentConflictException;
import clinic.model.AppointmentDateTimeComparator;
import clinic.model.AppointmentDepartmentComparator;
import clinic.model.AppointmentStatus;
import clinic.model.Department;
import clinic.model.Doctor;
import clinic.model.ILoginable;
import clinic.model.Patient;
import clinic.model.Receptionist;
import clinic.model.Staff;
import clinic.service.ClinicService;
import clinic.storage.CsvStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ClinicSystemTest {

    @Test
    void sampleDataMeetsAllRequirementsAndShowsAllThreeColors() {
        ClinicService service = new ClinicService(new CsvStorage(Paths.get("data")));

        assertTrue(service.getDoctors().size() >= 6, "Must have at least 6 doctors");
        assertTrue(service.getReceptionists().size() >= 2, "Must have at least 2 receptionists");
        assertTrue(service.getSortedPatients().size() >= 15, "Must have at least 15 patients");
        assertTrue(service.getAllAppointments().size() >= 40, "Must have at least 40 appointments");

        long distinctDepartments = service.getDoctors().stream()
                .map(Doctor::getDepartment)
                .distinct()
                .count();
        assertTrue(distinctDepartments >= 3, "Doctors must span at least 3 departments");

        // Verify all 3 colors (0 = green, 1..13 = orange, 14 = red) appear in both sample weeks
        for (LocalDate weekDate : Arrays.asList(LocalDate.of(2026, 12, 16), LocalDate.of(2026, 12, 22))) {
            boolean hasGreen = false;
            boolean hasOrange = false;
            boolean hasRed = false;
            for (Doctor d : service.getDoctors()) {
                for (LocalDate day : service.getWeekDays(weekDate)) {
                    int booked = service.getBookedSlotCount(d, day);
                    if (booked == 0) hasGreen = true;
                    else if (booked == ClinicService.SLOTS_PER_DAY) hasRed = true;
                    else hasOrange = true;
                }
            }
            assertTrue(hasGreen && hasOrange && hasRed,
                    "Week of " + weekDate + " should display green, orange, and red cells");
        }

        // Verify no sample appointment violates slot rules (excluding past-date check)
        for (Appointment a : service.getAllAppointments()) {
            if (!a.occupiesSlot()) {
                continue;
            }
            assertDoesNotThrow(() -> service.validateBookingRules(
                    a.getPatient(), a.getDoctor(), a.getDate(), a.getStartTime(), a.getId(), false),
                    "Sample appointment conflict: " + a);
        }
    }

    @Test
    void loginUsesILoginableAndPolymorphicRolesWork() {
        ClinicService service = new ClinicService(new CsvStorage(Paths.get("data")));

        assertNull(service.authenticate("admin", "wrong"));
        assertNull(service.authenticate("nonexistent", "admin"));

        Staff rec = service.authenticate("admin", "admin");
        assertNotNull(rec);
        ILoginable recLogin = rec;
        assertTrue(recLogin.isLoggedIn());
        assertTrue(rec.canBookAppointments());
        assertTrue(rec.canEditAppointments());
        assertTrue(rec.canCancelAppointments());
        assertTrue(rec.canManageDoctors());
        assertTrue(rec.canManageReceptionists());
        assertTrue(rec.canManagePatients());

        service.logout(recLogin);
        assertFalse(recLogin.isLoggedIn());

        Staff doc = service.authenticate("dr.ahmet", "1234");
        assertNotNull(doc);
        assertFalse(doc.canBookAppointments());
        assertFalse(doc.canEditAppointments());
        assertFalse(doc.canCancelAppointments());
        assertFalse(doc.canManageDoctors());
        assertFalse(doc.canManageReceptionists());
        assertFalse(doc.canManagePatients());

        // Find one appointment belonging to dr.ahmet and one belonging to another doctor
        Appointment ownAppt = service.getAllAppointments().stream()
                .filter(a -> a.getDoctor().getId().equals(doc.getId()) && a.occupiesSlot())
                .findFirst().orElseThrow();
        Appointment otherAppt = service.getAllAppointments().stream()
                .filter(a -> !a.getDoctor().getId().equals(doc.getId()) && a.occupiesSlot())
                .findFirst().orElseThrow();

        assertTrue(doc.canChangeStatus(ownAppt, AppointmentStatus.COMPLETED));
        assertTrue(doc.canChangeStatus(ownAppt, AppointmentStatus.NO_SHOW));
        assertFalse(doc.canChangeStatus(ownAppt, AppointmentStatus.CANCELLED));
        assertFalse(doc.canChangeStatus(ownAppt, AppointmentStatus.SCHEDULED));

        assertFalse(doc.canChangeStatus(otherAppt, AppointmentStatus.COMPLETED));
        assertFalse(doc.canChangeStatus(otherAppt, AppointmentStatus.NO_SHOW));
    }

    @Test
    void patientComparableSortsBySurnameThenNameThenNationalId() {
        Patient p1 = new Patient("P1", "22222222222", "Ali", "Demir", LocalDate.of(1990, 1, 1), "05320000001");
        Patient p2 = new Patient("P2", "11111111111", "Ali", "Demir", LocalDate.of(1992, 1, 1), "05320000002");
        Patient p3 = new Patient("P3", "33333333333", "Veli", "Demir", LocalDate.of(1991, 1, 1), "05320000003");
        Patient p4 = new Patient("P4", "44444444444", "Zeynep", "Acar", LocalDate.of(1995, 1, 1), "05320000004");

        List<Patient> list = Arrays.asList(p1, p3, p4, p2);
        Collections.sort(list);

        assertEquals(Arrays.asList(p4, p2, p1, p3), list);
    }

    @Test
    void appointmentComparatorsSortCorrectly() {
        Doctor cardio = new Doctor("D1", "Ahmet", "Yilmaz", "05320000001", Department.CARDIOLOGY, "d1", "p");
        Doctor ped = new Doctor("D2", "Zeynep", "Arslan", "05320000002", Department.PEDIATRICS, "d2", "p");
        Patient pat = new Patient("P1", "11111111111", "Can", "Yildiz", LocalDate.of(1995, 1, 1), "05320000003");

        Appointment a1 = new Appointment("A1", pat, ped, LocalDate.of(2026, 12, 21), LocalTime.of(9, 0), AppointmentStatus.SCHEDULED, "");
        Appointment a2 = new Appointment("A2", pat, cardio, LocalDate.of(2026, 12, 22), LocalTime.of(10, 0), AppointmentStatus.SCHEDULED, "");
        Appointment a3 = new Appointment("A3", pat, cardio, LocalDate.of(2026, 12, 21), LocalTime.of(14, 0), AppointmentStatus.SCHEDULED, "");

        List<Appointment> byDate = Arrays.asList(a2, a3, a1);
        byDate.sort(new AppointmentDateTimeComparator());
        assertEquals(Arrays.asList(a1, a3, a2), byDate);

        List<Appointment> byDept = Arrays.asList(a1, a2, a3);
        byDept.sort(new AppointmentDepartmentComparator());
        assertEquals(Arrays.asList(a3, a2, a1), byDept);
    }

    @Test
    void bookingValidationThrowsAppointmentConflictException(@TempDir Path tempDir) throws Exception {
        ClinicService service = new ClinicService(new CsvStorage(tempDir));
        Doctor d1 = service.addDoctor("Ahmet", "Yilmaz", "0532-111-1111", Department.CARDIOLOGY, "dr1", "1234");
        Doctor d2 = service.addDoctor("Murat", "Demir", "0532-222-2222", Department.DERMATOLOGY, "dr2", "1234");
        Patient p1 = service.addPatient("12345678901", "Can", "Yildiz", LocalDate.of(1995, 5, 5), "0532-333-3333");
        Patient p2 = service.addPatient("12345678902", "Ece", "Kaya", LocalDate.of(1996, 6, 6), "0532-444-4444");

        LocalDate nextMonday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        LocalDate nextSaturday = nextMonday.plusDays(5);
        LocalDate yesterday = LocalDate.now().minusDays(1);
        while (yesterday.getDayOfWeek() == DayOfWeek.SATURDAY || yesterday.getDayOfWeek() == DayOfWeek.SUNDAY) {
            yesterday = yesterday.minusDays(1);
        }

        // Weekend rejected
        assertThrows(AppointmentConflictException.class,
                () -> service.bookAppointment(p1, d1, nextSaturday, LocalTime.of(10, 0), ""));

        // Lunch break rejected
        assertThrows(AppointmentConflictException.class,
                () -> service.bookAppointment(p1, d1, nextMonday, LocalTime.of(12, 0), ""));
        assertThrows(AppointmentConflictException.class,
                () -> service.bookAppointment(p1, d1, nextMonday, LocalTime.of(12, 30), ""));

        // Outside working hours rejected
        assertThrows(AppointmentConflictException.class,
                () -> service.bookAppointment(p1, d1, nextMonday, LocalTime.of(8, 30), ""));
        assertThrows(AppointmentConflictException.class,
                () -> service.bookAppointment(p1, d1, nextMonday, LocalTime.of(17, 0), ""));

        // Non-30-minute boundary rejected
        assertThrows(AppointmentConflictException.class,
                () -> service.bookAppointment(p1, d1, nextMonday, LocalTime.of(10, 15), ""));

        // Past appointment rejected
        LocalDate pastWeekday = yesterday;
        assertThrows(AppointmentConflictException.class,
                () -> service.bookAppointment(p1, d1, pastWeekday, LocalTime.of(9, 0), ""));

        // Valid booking succeeds
        Appointment booked = service.bookAppointment(p1, d1, nextMonday, LocalTime.of(10, 0), "Checkup");
        assertEquals(1, service.getBookedSlotCount(d1, nextMonday));

        // Double booking same doctor rejected
        assertThrows(AppointmentConflictException.class,
                () -> service.bookAppointment(p2, d1, nextMonday, LocalTime.of(10, 0), ""));

        // Double booking same patient with another doctor rejected
        assertThrows(AppointmentConflictException.class,
                () -> service.bookAppointment(p1, d2, nextMonday, LocalTime.of(10, 0), ""));

        // Cancelling frees the slot
        Staff admin = service.authenticate("admin", "admin");
        service.cancelAppointment(booked, admin);
        assertEquals(0, service.getBookedSlotCount(d1, nextMonday));

        // Now another patient can book the freed slot
        Appointment rebooked = service.bookAppointment(p2, d1, nextMonday, LocalTime.of(10, 0), "Rebooked");
        assertNotNull(rebooked);

        // Verify persistence reloads cleanly from CSV
        ClinicService reloaded = new ClinicService(new CsvStorage(tempDir));
        assertEquals(2, reloaded.getAllAppointments().size());
        assertEquals(1, reloaded.getBookedSlotCount(d1, nextMonday));
    }

    @Test
    void dataEntryValidationAndBonusFeaturesWork(@TempDir Path tempDir) throws Exception {
        ClinicService service = new ClinicService(new CsvStorage(tempDir));
        Doctor doc = service.addDoctor("Ahmet", "Yilmaz", "0532-111-1111", Department.CARDIOLOGY, "dr1", "1234");
        Patient pat = service.addPatient("11122233344", "Merve", "Koc", LocalDate.of(1993, 3, 10), "0532-555-0001");

        // Invalid national ID (not 11 digits)
        assertThrows(IllegalArgumentException.class,
                () -> service.addPatient("12345", "Test", "User", LocalDate.of(1990, 1, 1), "0532-555-0002"));

        // Duplicate national ID
        assertThrows(IllegalArgumentException.class,
                () -> service.addPatient("11122233344", "Other", "Person", LocalDate.of(1990, 1, 1), "0532-555-0002"));

        // Invalid phone
        assertThrows(IllegalArgumentException.class,
                () -> service.addPatient("99988877766", "Test", "User", LocalDate.of(1990, 1, 1), "abc"));

        // Duplicate staff username across doctors and receptionists
        assertThrows(IllegalArgumentException.class,
                () -> service.addReceptionist("Dup", "User", "0532-555-0003", "dr1", "pass"));

        // Bonus: Search
        assertEquals(1, service.searchPatients("merve").size());
        assertEquals(1, service.searchPatients("11122233344").size());
        assertEquals(0, service.searchPatients("zzzz").size());

        // Bonus: Statistics & Export
        LocalDate nextTuesday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.TUESDAY));
        service.bookAppointment(pat, doc, nextTuesday, LocalTime.of(14, 0), "Heart check");
        Map<Department, Integer> stats = service.getWeeklyDepartmentCounts(nextTuesday);
        assertEquals(1, stats.get(Department.CARDIOLOGY));

        Path exportFile = tempDir.resolve("schedule.txt");
        service.exportDoctorDailySchedule(doc, nextTuesday, exportFile);
        String content = Files.readString(exportFile);
        assertTrue(content.contains("Merve Koc"));
        assertTrue(content.contains("14:00-14:30"));
        assertTrue(content.contains("LUNCH BREAK"));

        // Doctor cannot delete patient; receptionist can and associated appointments are removed
        assertThrows(IllegalArgumentException.class, () -> service.deletePatient(pat, doc));
        Staff admin = service.authenticate("admin", "admin");
        service.deletePatient(pat, admin);
        assertTrue(service.getSortedPatients().isEmpty());
        assertTrue(service.getAllAppointments().isEmpty());

        ClinicService reloaded = new ClinicService(new CsvStorage(tempDir));
        assertTrue(reloaded.getSortedPatients().isEmpty());
        assertTrue(reloaded.getAllAppointments().isEmpty());
    }

    @Test
    void noInstanceofRoleChecksExistInSourceCode() throws IOException {
        Path srcDir = Paths.get("src/main/java");
        try (var stream = Files.walk(srcDir)) {
            List<Path> javaFiles = stream.filter(p -> p.toString().endsWith(".java")).toList();
            for (Path file : javaFiles) {
                String content = Files.readString(file);
                assertFalse(content.contains("instanceof"),
                        "Source file must not use instanceof for role checks: " + file);
            }
        }
    }
}
