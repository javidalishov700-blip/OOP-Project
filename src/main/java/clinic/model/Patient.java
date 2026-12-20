package clinic.model;

import java.time.LocalDate;

public class Patient extends Person implements Comparable<Patient> {
    private String nationalId;
    private LocalDate birthDate;

    public Patient(String id, String nationalId, String name, String surname, LocalDate birthDate, String phone) {
        super(id, name, surname, phone);
        this.nationalId = nationalId;
        this.birthDate = birthDate;
    }

    public String getNationalId() {
        return nationalId;
    }

    public void setNationalId(String nationalId) {
        this.nationalId = nationalId;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDate birthDate) {
        this.birthDate = birthDate;
    }

    @Override
    public int compareTo(Patient other) {
        int surnameCmp = this.getSurname().compareToIgnoreCase(other.getSurname());
        if (surnameCmp != 0) {
            return surnameCmp;
        }
        int nameCmp = this.getName().compareToIgnoreCase(other.getName());
        if (nameCmp != 0) {
            return nameCmp;
        }
        return this.nationalId.compareTo(other.nationalId);
    }

    @Override
    public String toString() {
        return getFullName() + " (" + nationalId + ")";
    }
}
