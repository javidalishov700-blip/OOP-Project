# Clinic Appointment System

A desktop Clinic Appointment System built with Java 21 and JavaFX 21 for managing doctors, receptionists, patients, and weekly clinic schedules.

## Requirements

- **Java:** JDK 21 (tested with OpenJDK 21)
- **JavaFX:** 21.0.4 (managed automatically via Maven `pom.xml`)
- **Build Tool:** Apache Maven 3.8+
- **External Libraries:** Only JavaFX (`javafx-controls`, `javafx-graphics`) for runtime and JUnit 5 (`junit-jupiter`) for unit tests. Data persistence uses plain CSV files stored in the `data/` directory.

## How to Run

### Using Maven Wrapper (No separate Maven installation required)

From the project root directory:

- **Windows (Command Prompt / PowerShell):**
  ```bat
  mvnw.cmd javafx:run
  ```
- **macOS / Linux:**
  ```bash
  ./mvnw javafx:run
  ```

If Maven (`mvn`) is already installed on your system, you can also run `mvn javafx:run` or run unit tests with `mvnw.cmd test` / `./mvnw test`.

### Using IntelliJ IDEA

1. Open the project folder (`pom.xml`) as a Maven project and wait for dependencies to download.
2. Make sure the Project SDK is set to **Java 21**.
3. Run the `clinic.Launcher` class (or run the Maven goal `javafx:run` from the Maven tool window).
4. Ensure the Working Directory is set to the project root so the application reads and writes the CSV files in `data/`.

## Login Credentials

Only staff members (receptionists and doctors) can log in. Patients do not have login accounts.

| Role | Name | Department | Username | Password |
| --- | --- | --- | --- | --- |
| Receptionist | Elif Sahin | - | `admin` | `admin` |
| Receptionist | Burak Celik | - | `burak` | `1234` |
| Doctor | Dr. Ahmet Yilmaz | Cardiology | `dr.ahmet` | `1234` |
| Doctor | Dr. Selin Kaya | Cardiology | `dr.selin` | `1234` |
| Doctor | Dr. Murat Demir | Dermatology | `dr.murat` | `1234` |
| Doctor | Dr. Zeynep Arslan | Pediatrics | `dr.zeynep` | `1234` |
| Doctor | Dr. Kemal Ozturk | Orthopedics | `dr.kemal` | `1234` |
| Doctor | Dr. Deniz Aydin | Neurology | `dr.deniz` | `1234` |

## Completed Bonus Tasks

All four optional bonus tasks have been implemented:

1. **Live Patient Search:** The Patients tab filters the sorted patient table in real time as the user types a name, surname, or 11-digit national ID.
2. **Statistics Screen:** The Statistics tab displays a weekly appointments-per-department bar chart drawn manually with JavaFX `Rectangle`, `Line`, and `Text` shapes (without using built-in JavaFX chart classes).
3. **Export Daily Schedule:** Inside the Day View dialog for any doctor and date, the **Export Schedule (.txt)** button writes a formatted, printable text file listing all 14 slots and the lunch break.
4. **Today's Reminder:** Immediately after a staff member signs in, a modal pop-up displays today's active appointments (all clinic appointments for a receptionist, or only their own appointments for a doctor).

## Project Structure

- `src/main/java/clinic/model/` - Domain classes (`Person`, `Staff`, `Doctor`, `Receptionist`, `Patient`, `Appointment`), interfaces (`ILoginable`), enums (`Department`, `AppointmentStatus`), comparators (`AppointmentDateTimeComparator`, `AppointmentDepartmentComparator`), and checked exception (`AppointmentConflictException`).
- `src/main/java/clinic/storage/` - `CsvStorage` for loading and saving CSV files in `data/`.
- `src/main/java/clinic/service/` - `ClinicService` for authentication, clinic rule validation, appointment scheduling, sorting, search, statistics, and text export.
- `src/main/java/clinic/ui/` - JavaFX views and dialogs (`LoginView`, `EcgCanvas`, `MainView`, `TimetablePane`, `DayViewDialog`, `PatientListPane`, `AppointmentListPane`, `StatisticsPane`, `DoctorManagementPane`, `ReceptionistManagementPane`, and modal forms).
- `data/` - Pre-populated sample CSV data (`doctors.csv`, `receptionists.csv`, `patients.csv`, `appointments.csv`) containing 6 doctors across 5 departments, 2 receptionists, 18 patients, and 62 appointments spread over three weeks (including green, orange, and red timetable days).
- `docs/` - UML class diagram (`uml_class_diagram.png` and `uml_class_diagram.pdf`).