package clinic.ui;

import javafx.scene.control.DatePicker;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public final class DatePickerHelper {
    private static final DateTimeFormatter ISO_FMT = DateTimeFormatter.ISO_LOCAL_DATE;

    private DatePickerHelper() {
    }

    public static void configureSafeConverter(DatePicker picker) {
        picker.setPromptText("YYYY-MM-DD");
        picker.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate date) {
                return date == null ? "" : ISO_FMT.format(date);
            }

            @Override
            public LocalDate fromString(String text) {
                if (text == null || text.trim().isEmpty()) {
                    return null;
                }
                try {
                    return LocalDate.parse(text.trim(), ISO_FMT);
                } catch (DateTimeParseException e) {
                    return null;
                }
            }
        });
    }

    public static LocalDate readDateStrict(DatePicker picker, String fieldName) {
        String text = picker.getEditor().getText();
        if (text == null || text.trim().isEmpty()) {
            return picker.getValue();
        }
        try {
            LocalDate parsed = LocalDate.parse(text.trim(), ISO_FMT);
            picker.setValue(parsed);
            return parsed;
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(fieldName + " must be a valid date in YYYY-MM-DD format.");
        }
    }
}
