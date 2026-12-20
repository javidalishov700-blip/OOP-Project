package clinic.model;

import java.util.List;

public abstract class Staff extends Person implements ILoginable {
    private String username;
    private String password;
    private boolean loggedIn;

    protected Staff(String id, String name, String surname, String phone, String username, String password) {
        super(id, name, surname, phone);
        this.username = username;
        this.password = password;
        this.loggedIn = false;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    @Override
    public boolean login(String username, String password) {
        if (username == null || password == null) {
            return false;
        }
        if (this.username.equals(username.trim()) && this.password.equals(password)) {
            this.loggedIn = true;
            return true;
        }
        return false;
    }

    @Override
    public void logout() {
        this.loggedIn = false;
    }

    @Override
    public boolean isLoggedIn() {
        return loggedIn;
    }

    public abstract String getRoleName();

    public abstract boolean canBookAppointments();

    public abstract boolean canEditAppointments();

    public abstract boolean canCancelAppointments();

    public abstract boolean canManageDoctors();

    public abstract boolean canManageReceptionists();

    public abstract boolean canManagePatients();

    public abstract boolean canChangeStatus(Appointment appointment, AppointmentStatus newStatus);

    public abstract List<AppointmentStatus> getAllowedStatusOptions(Appointment appointment);

    public abstract boolean isRelevantForTodayReminder(Appointment appointment);

    @Override
    public String toString() {
        return getFullName() + " [" + getRoleName() + "]";
    }
}
