package clinic.model;

import java.util.Comparator;

public class AppointmentDateTimeComparator implements Comparator<Appointment> {

    @Override
    public int compare(Appointment a1, Appointment a2) {
        int dateCmp = a1.getDate().compareTo(a2.getDate());
        if (dateCmp != 0) {
            return dateCmp;
        }
        int timeCmp = a1.getStartTime().compareTo(a2.getStartTime());
        if (timeCmp != 0) {
            return timeCmp;
        }
        return a1.getId().compareTo(a2.getId());
    }
}
