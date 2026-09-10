package app.support;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public final class TestCsvSamples {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private TestCsvSamples() {
    }

    public static String headerLine() {
        return "student_id,name,surname,uni_email,private_email,phone,postal_address,"
            + "dob,birth_place,degree,field_of_study,examination_regulations,"
            + "title,examiner,reviewer,start_date,end_date,submitted_date,"
            + "preferred_lang,alumni_participation,requirement_met,comment,"
            + "research_group,extension_1,extension_2,first_review_deadline,"
            + "first_review_received_date,defense_date,degree_completion_date,"
            + "certificate_issued,certificate_issue_date,form_version,is_external_thesis,"
            + "registration_email_sent,submission_email_sent,deadline_email_sent";
    }

    public static String validDataLine(String suffix) {
        LocalDate dob = LocalDate.of(1998, 5, 20);
        LocalDate start = LocalDate.of(2024, 1, 15);
        return String.join(",",
            "STU" + suffix,
            "Max",
            "Mustermann",
            "max." + suffix + "@uni-marburg.de",
            "",
            "",
            "",
            dob.format(DATE),
            "Marburg",
            "Master",
            "Computer Science",
            "MPO 2020",
            "\"An analysis of thesis management systems in universities\"",
            "Prof. Dr. John Smith",
            "Prof. Dr. Alice Brown",
            start.format(DATE),
            "",
            "",
            "DE",
            "0",
            "0",
            "",
            "",
            "",
            "",
            "",
            "",
            "",
            "",
            "0",
            "",
            "",
            "0",
            "0",
            "0",
            "0"
        );
    }
}
