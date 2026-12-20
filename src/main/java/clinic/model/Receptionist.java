package clinic.model;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class Receptionist extends Staff {

    public Receptionist(String id, String name, String surname, String phone, String username, String password) {
        super(id, name, surname, phone, username, password);
    }

    @Override
    public String getRoleName() {
        return "Receptionist";
    }

    @Override
    public boolean canBookAppointments() {
        return true;
    }

    @Override
    public boolean canEditAppointments() {
        return true;
    }

    @Override
    public boolean canCancelAppointments() {
        return true;
    }

    @Override
    public boolean canManageDoctors() {
        return true;
    }

    @Override
    public boolean canManageReceptionists() {
        return true;
    }

    @Override
    public boolean canManagePatients() {
        return true;
    }

    @Override
    public boolean canChangeStatus(Appointment appointment, AppointmentStatus newStatus) {
        return appointment != null && newStatus != null;
    }

    @Override
    public List<AppointmentStatus> getAllowedStatusOptions(Appointment appointment) {
        if (appointment == null) {
            return Collections.emptyList();
        }
        return Arrays.asList(AppointmentStatus.values());
    }

    @Override
    public boolean isRelevantForTodayReminder(Appointment appointment) {
        return appointment != null;
    }

    @Override
    public String toString() {
        return getFullName() + " (Receptionist)";
    }
}
