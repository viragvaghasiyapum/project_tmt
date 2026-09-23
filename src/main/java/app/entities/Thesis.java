package app.entities;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
    name = "thesis",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_thesis_duplicate_key_norm",
            columnNames = {"student_id", "degree", "field_of_study", "submitted_date_norm"}
        )
    },
    indexes = {
    @Index(name = "idx_thesis_student_id", columnList = "student_id"),
    @Index(name = "idx_thesis_examiner", columnList = "examiner"),
    @Index(name = "idx_thesis_reviewer", columnList = "reviewer"),
    @Index(name = "idx_thesis_start_date", columnList = "start_date"),
    @Index(name = "idx_thesis_end_date", columnList = "end_date"),
    @Index(name = "idx_thesis_submitted_date", columnList = "submitted_date"),
    @Index(name = "idx_thesis_deadline_pending", columnList = "submitted_date, end_date, deadline_email_sent"),
    @Index(name = "idx_thesis_registration_pending", columnList = "registration_email_sent"),
    @Index(name = "idx_thesis_submission_pending", columnList = "submission_email_sent"),
    @Index(name = "idx_thesis_updated_at", columnList = "updated_at")
})
public class Thesis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Student information (merged from Student entity)
    @Column(name = "student_id", nullable = false)
    private String studentId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "surname", nullable = false)
    private String surname;

    @Column(name = "uni_email", nullable = false)
    private String uniEmail;

    @Column(name = "private_email")
    private String privateEmail;

    @Column(name = "postal_address")
    private String postalAddress;

    @Column(name = "phone")
    private String phone;

    @Column(name = "dob", nullable = false)
    private LocalDate dob;

    @Column(name = "birth_place", nullable = false)
    private String birthPlace;

    @Column(name = "degree", nullable = false)
    private String degree;

    @Column(name = "field_of_study", nullable = false)
    private String fieldOfStudy;

    @Column(name = "examination_regulations", nullable = false)
    private String examinationRegulations;

    // Thesis information
    @Column(name = "examiner", nullable = false)
    private String examiner;

    @Column(name = "reviewer", nullable = false)
    private String reviewer;

    @Column(name = "title", nullable = false, columnDefinition = "TEXT")
    private String title;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "submitted_date")
    private LocalDate submittedDate;

    @Column(
        name = "submitted_date_norm",
        insertable = false,
        updatable = false,
        columnDefinition = "DATE AS (COALESCE(submitted_date, DATE '1400-01-01'))"
    )
    private LocalDate submittedDateNorm;

    @Column(name = "preferred_lang")
    private String preferredLang = "DE";

    @Column(name = "alumni_participation")
    private Boolean alumniParticipation = false;

    @Column(name = "requirement_met", nullable = false)
    private Boolean requirementMet = false;

    @Column(name = "comment", columnDefinition = "TEXT")
    private String comment;

    @Column(name = "registration_email_sent", nullable = false, columnDefinition = "BOOLEAN DEFAULT FALSE")
    private boolean registrationEmailSent = false;

    @Column(name = "submission_email_sent", nullable = false, columnDefinition = "BOOLEAN DEFAULT FALSE")
    private boolean submissionEmailSent = false;

    @Column(name = "deadline_email_sent", nullable = false, columnDefinition = "BOOLEAN DEFAULT FALSE")
    private boolean deadlineEmailSent = false;

    @Column(name = "research_group")
    private String researchGroup;

    @Column(name = "extension_1")
    private LocalDate extension1;

    @Column(name = "extension_2")
    private LocalDate extension2;

    @Column(name = "first_review_deadline")
    private LocalDate firstReviewDeadline;

    @Column(name = "first_review_received_date")
    private LocalDate firstReviewReceivedDate;

    @Column(name = "defense_date")
    private LocalDate defenseDate;

    @Column(name = "degree_completion_date")
    private LocalDate degreeCompletionDate;

    @Column(name = "certificate_issued", columnDefinition = "BOOLEAN DEFAULT FALSE")
    private Boolean certificateIssued = false;

    @Column(name = "certificate_issue_date")
    private LocalDate certificateIssueDate;

    @Column(name = "form_version")
    private String formVersion;

    @Column(name = "is_external_thesis", columnDefinition = "BOOLEAN DEFAULT FALSE")
    private Boolean isExternalThesis = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // JavaFX properties for UI binding
    private transient javafx.beans.property.BooleanProperty selected;

    // Constructors
    public Thesis() {
        this.selected = new javafx.beans.property.SimpleBooleanProperty(false);
    }

    public Thesis(String studentId, String name, String surname, String uniEmail, String examiner, String reviewer, String title, LocalDate startDate) {
        this();
        this.studentId = studentId;
        this.name = name;
        this.surname = surname;
        this.uniEmail = uniEmail;
        this.examiner = examiner;
        this.reviewer = reviewer;
        this.title = title;
        this.startDate = startDate;
    }

    // Getters and setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    // Student information getters/setters
    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSurname() {
        return surname;
    }

    public void setSurname(String surname) {
        this.surname = surname;
    }

    public String getUniEmail() {
        return uniEmail;
    }

    public void setUniEmail(String uniEmail) {
        this.uniEmail = uniEmail;
    }

    public String getPrivateEmail() {
        return privateEmail;
    }

    public void setPrivateEmail(String privateEmail) {
        this.privateEmail = privateEmail;
    }

    public String getPostalAddress() {
        return postalAddress;
    }

    public void setPostalAddress(String postalAddress) {
        this.postalAddress = postalAddress;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public LocalDate getDob() {
        return dob;
    }

    public void setDob(LocalDate dob) {
        this.dob = dob;
    }

    public String getBirthPlace() {
        return birthPlace;
    }

    public void setBirthPlace(String birthPlace) {
        this.birthPlace = birthPlace;
    }

    public String getDegree() {
        return degree;
    }

    public void setDegree(String degree) {
        this.degree = degree;
    }

    public String getFieldOfStudy() {
        return fieldOfStudy;
    }

    public void setFieldOfStudy(String fieldOfStudy) {
        this.fieldOfStudy = fieldOfStudy;
    }

    public String getExaminationRegulations() {
        return examinationRegulations;
    }

    public void setExaminationRegulations(String examinationRegulations) {
        this.examinationRegulations = examinationRegulations;
    }

    // Thesis information getters/setters
    public String getExaminer() {
        return examiner;
    }

    public void setExaminer(String examiner) {
        this.examiner = examiner;
    }

    public String getReviewer() {
        return reviewer;
    }

    public void setReviewer(String reviewer) {
        this.reviewer = reviewer;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public LocalDate getSubmittedDate() {
        return submittedDate;
    }

    public void setSubmittedDate(LocalDate submittedDate) {
        this.submittedDate = submittedDate;
    }

    public String getPreferredLang() {
        return preferredLang;
    }

    public void setPreferredLang(String preferredLang) {
        this.preferredLang = preferredLang;
    }

    public Boolean getAlumniParticipation() {
        return alumniParticipation;
    }

    public void setAlumniParticipation(Boolean alumniParticipation) {
        this.alumniParticipation = alumniParticipation;
    }

    public Boolean getRequirementMet() {
        return requirementMet;
    }

    public void setRequirementMet(Boolean requirementMet) {
        this.requirementMet = requirementMet;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public boolean getRegistrationEmailSent() {
        return registrationEmailSent;
    }

    public void setRegistrationEmailSent(boolean registrationEmailSent) {
        this.registrationEmailSent = registrationEmailSent;
    }

    public boolean getSubmissionEmailSent() {
        return submissionEmailSent;
    }

    public void setSubmissionEmailSent(boolean submissionEmailSent) {
        this.submissionEmailSent = submissionEmailSent;
    }

    public boolean getDeadlineEmailSent() {
        return deadlineEmailSent;
    }

    public void setDeadlineEmailSent(boolean deadlineEmailSent) {
        this.deadlineEmailSent = deadlineEmailSent;
    }

    public String getResearchGroup() {
        return researchGroup;
    }

    public void setResearchGroup(String researchGroup) {
        this.researchGroup = researchGroup;
    }

    public LocalDate getExtension1() {
        return extension1;
    }

    public void setExtension1(LocalDate extension1) {
        this.extension1 = extension1;
    }

    public LocalDate getExtension2() {
        return extension2;
    }

    public void setExtension2(LocalDate extension2) {
        this.extension2 = extension2;
    }

    /**
     * The governing submission deadline: the latest of the original end date and any
     * granted extensions. Not persisted — derived from endDate/extension1/extension2.
     * Extensions supersede the original deadline (extension2 comes after extension1,
     * which comes after endDate), so the most recent non-null value wins.
     */
    @Transient
    public LocalDate getEffectiveDeadline() {
        LocalDate effectiveDeadline = endDate;
        if (extension1 != null && (effectiveDeadline == null || extension1.isAfter(effectiveDeadline))) {
            effectiveDeadline = extension1;
        }
        if (extension2 != null && (effectiveDeadline == null || extension2.isAfter(effectiveDeadline))) {
            effectiveDeadline = extension2;
        }
        return effectiveDeadline;
    }

    public LocalDate getFirstReviewDeadline() {
        return firstReviewDeadline;
    }

    public void setFirstReviewDeadline(LocalDate firstReviewDeadline) {
        this.firstReviewDeadline = firstReviewDeadline;
    }

    public LocalDate getFirstReviewReceivedDate() {
        return firstReviewReceivedDate;
    }

    public void setFirstReviewReceivedDate(LocalDate firstReviewReceivedDate) {
        this.firstReviewReceivedDate = firstReviewReceivedDate;
    }

    public LocalDate getDefenseDate() {
        return defenseDate;
    }

    public void setDefenseDate(LocalDate defenseDate) {
        this.defenseDate = defenseDate;
    }

    public LocalDate getDegreeCompletionDate() {
        return degreeCompletionDate;
    }

    public void setDegreeCompletionDate(LocalDate degreeCompletionDate) {
        this.degreeCompletionDate = degreeCompletionDate;
    }

    public Boolean getCertificateIssued() {
        return certificateIssued;
    }

    public void setCertificateIssued(Boolean certificateIssued) {
        this.certificateIssued = certificateIssued;
    }

    public LocalDate getCertificateIssueDate() {
        return certificateIssueDate;
    }

    public void setCertificateIssueDate(LocalDate certificateIssueDate) {
        this.certificateIssueDate = certificateIssueDate;
    }

    public String getFormVersion() {
        return formVersion;
    }

    public void setFormVersion(String formVersion) {
        this.formVersion = formVersion;
    }

    public Boolean getIsExternalThesis() {
        return isExternalThesis;
    }

    public void setIsExternalThesis(Boolean isExternalThesis) {
        this.isExternalThesis = isExternalThesis;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public javafx.beans.property.BooleanProperty selectedProperty() {
        if (selected == null) {
            selected = new javafx.beans.property.SimpleBooleanProperty(false);
        }
        return selected;
    }

    public boolean isSelected() {
        return selectedProperty().get();
    }

    public void setSelected(boolean selected) {
        selectedProperty().set(selected);
    }

    // Utility methods
    public String getFullName() {
        return name + " " + surname;
    }

    @Override
    public String toString() {
        return "Thesis{" +
                "id=" + id +
                ", studentId='" + studentId + '\'' +
                ", name='" + name + '\'' +
                ", surname='" + surname + '\'' +
                ", title='" + title + '\'' +
                ", examiner='" + examiner + '\'' +
                ", reviewer='" + reviewer + '\'' +
                ", startDate=" + startDate +
                '}';
    }
}
