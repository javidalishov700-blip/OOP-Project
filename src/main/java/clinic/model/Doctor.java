package clinic.model;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class Doctor extends Staff {
    private Department department;

    public Doctor(String id, String name, String surname, String phone,
                  Department department, String username, String password) {
        super(id, name, surname, phone, username, password);
        this.department = department;
    }

    public Department getDepartment() {
        return department;
    }

    public void setDepartment(Department department) {
        this.department = department;
    }

    @Override
    public String getRoleName() {
        return "Doctor";
    }

    @Override
    public boolean canBookAppointments() {
        return false;
    }

    @Override
    public boolean canEditAppointments() {
        return false;
    }

    @Override
    public boolean canCancelAppointments() {
        return false;
    }

    @Override
    public boolean canManageDoctors() {
        return false;
    }

    @Override
    public boolean canManageReceptionists() {
        return false;
    }

    @Override
    public boolean canManagePatients() {
        return false;
    }

    @Override
    public boolean canChangeStatus(Appointment appointment, AppointmentStatus newStatus) {
        if (appointment == null || newStatus == null) {
            return false;
        }
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            return false;
        }
        boolean isOwnAppointment = appointment.getDoctor() != null
                && this.getId().equals(appointment.getDoctor().getId());
        boolean isAllowedStatus = newStatus == AppointmentStatus.COMPLETED
                || newStatus == AppointmentStatus.NO_SHOW;
        return isOwnAppointment && isAllowedStatus;
    }

    @Override
    public List<AppointmentStatus> getAllowedStatusOptions(Appointment appointment) {
        if (appointment == null || appointment.getDoctor() == null
                || !this.getId().equals(appointment.getDoctor().getId())
                || appointment.getStatus() == AppointmentStatus.CANCELLED) {
            return Collections.emptyList();
        }
        return Arrays.asList(AppointmentStatus.COMPLETED, AppointmentStatus.NO_SHOW);
    }

    @Override
    public boolean isRelevantForTodayReminder(Appointment appointment) {
        return appointment != null
                && appointment.getDoctor() != null
                && this.getId().equals(appointment.getDoctor().getId());
    }

    @Override
    public String toString() {
        return "Dr. " + getFullName() + " (" + department.getDisplayName() + ")";
    }
}
