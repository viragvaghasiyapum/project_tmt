package app.entities;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "thesis")
public class Thesis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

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

    public Thesis(Student student, String examiner, String reviewer, String title, LocalDate startDate) {
        this();
        this.student = student;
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

    public Student getStudent() {
        return student;
    }

    public void setStudent(Student student) {
        this.student = student;
    }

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

    @Override
    public String toString() {
        return "Thesis{" +
                "id=" + id +
                ", title='" + title + '\'' +
                ", examiner='" + examiner + '\'' +
                ", reviewer='" + reviewer + '\'' +
                ", startDate=" + startDate +
                '}';
    }
}