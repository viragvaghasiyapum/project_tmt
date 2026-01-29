package app.services;

import java.time.LocalDate;

/**
 * Filter criteria for thesis queries
 * Used to build dynamic WHERE clauses for database-level filtering
 */
public class FilterCriteria {
    // Student filters
    private String studentIdFrom;
    private String studentIdTo;
    private String studentName;
    private String studentEmail;
    private String degree;
    private String fieldOfStudy;
    private String examRegulations;
    
    // Thesis filters
    private String title;
    private String examiner;
    private String reviewer;
    private LocalDate startDateFrom;
    private LocalDate startDateTo;
    private LocalDate endDateFrom;
    private LocalDate endDateTo;
    private LocalDate submittedDateFrom;
    private LocalDate submittedDateTo;
    private LocalDate createdAtFrom;
    private LocalDate createdAtTo;
    private LocalDate updatedAtFrom;
    private LocalDate updatedAtTo;
    private String preferredLang;
    private String comment;
    
    // Boolean filters (null = any, true/false = specific value)
    private Boolean alumniParticipation;
    private Boolean requirementMet;
    private Boolean registrationEmailSent;
    private Boolean submissionEmailSent;
    private Boolean deadlineEmailSent;
    
    // Getters and setters
    public String getStudentIdFrom() { return studentIdFrom; }
    public void setStudentIdFrom(String studentIdFrom) { this.studentIdFrom = studentIdFrom; }
    
    public String getStudentIdTo() { return studentIdTo; }
    public void setStudentIdTo(String studentIdTo) { this.studentIdTo = studentIdTo; }
    
    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }
    
    public String getStudentEmail() { return studentEmail; }
    public void setStudentEmail(String studentEmail) { this.studentEmail = studentEmail; }
    
    public String getDegree() { return degree; }
    public void setDegree(String degree) { this.degree = degree; }
    
    public String getFieldOfStudy() { return fieldOfStudy; }
    public void setFieldOfStudy(String fieldOfStudy) { this.fieldOfStudy = fieldOfStudy; }
    
    public String getExamRegulations() { return examRegulations; }
    public void setExamRegulations(String examRegulations) { this.examRegulations = examRegulations; }
    
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    
    public String getExaminer() { return examiner; }
    public void setExaminer(String examiner) { this.examiner = examiner; }
    
    public String getReviewer() { return reviewer; }
    public void setReviewer(String reviewer) { this.reviewer = reviewer; }
    
    public LocalDate getStartDateFrom() { return startDateFrom; }
    public void setStartDateFrom(LocalDate startDateFrom) { this.startDateFrom = startDateFrom; }
    
    public LocalDate getStartDateTo() { return startDateTo; }
    public void setStartDateTo(LocalDate startDateTo) { this.startDateTo = startDateTo; }
    
    public LocalDate getEndDateFrom() { return endDateFrom; }
    public void setEndDateFrom(LocalDate endDateFrom) { this.endDateFrom = endDateFrom; }
    
    public LocalDate getEndDateTo() { return endDateTo; }
    public void setEndDateTo(LocalDate endDateTo) { this.endDateTo = endDateTo; }
    
    public LocalDate getSubmittedDateFrom() { return submittedDateFrom; }
    public void setSubmittedDateFrom(LocalDate submittedDateFrom) { this.submittedDateFrom = submittedDateFrom; }
    
    public LocalDate getSubmittedDateTo() { return submittedDateTo; }
    public void setSubmittedDateTo(LocalDate submittedDateTo) { this.submittedDateTo = submittedDateTo; }
    
    public LocalDate getCreatedAtFrom() { return createdAtFrom; }
    public void setCreatedAtFrom(LocalDate createdAtFrom) { this.createdAtFrom = createdAtFrom; }
    
    public LocalDate getCreatedAtTo() { return createdAtTo; }
    public void setCreatedAtTo(LocalDate createdAtTo) { this.createdAtTo = createdAtTo; }
    
    public LocalDate getUpdatedAtFrom() { return updatedAtFrom; }
    public void setUpdatedAtFrom(LocalDate updatedAtFrom) { this.updatedAtFrom = updatedAtFrom; }
    
    public LocalDate getUpdatedAtTo() { return updatedAtTo; }
    public void setUpdatedAtTo(LocalDate updatedAtTo) { this.updatedAtTo = updatedAtTo; }
    
    public String getPreferredLang() { return preferredLang; }
    public void setPreferredLang(String preferredLang) { this.preferredLang = preferredLang; }
    
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    
    public Boolean getAlumniParticipation() { return alumniParticipation; }
    public void setAlumniParticipation(Boolean alumniParticipation) { this.alumniParticipation = alumniParticipation; }
    
    public Boolean getRequirementMet() { return requirementMet; }
    public void setRequirementMet(Boolean requirementMet) { this.requirementMet = requirementMet; }
    
    public Boolean getRegistrationEmailSent() { return registrationEmailSent; }
    public void setRegistrationEmailSent(Boolean registrationEmailSent) { this.registrationEmailSent = registrationEmailSent; }
    
    public Boolean getSubmissionEmailSent() { return submissionEmailSent; }
    public void setSubmissionEmailSent(Boolean submissionEmailSent) { this.submissionEmailSent = submissionEmailSent; }
    
    public Boolean getDeadlineEmailSent() { return deadlineEmailSent; }
    public void setDeadlineEmailSent(Boolean deadlineEmailSent) { this.deadlineEmailSent = deadlineEmailSent; }
    
    /**
     * Check if any filter is set
     */
    public boolean hasFilters() {
        return studentIdFrom != null || studentIdTo != null ||
               studentName != null || studentEmail != null ||
               degree != null || fieldOfStudy != null || examRegulations != null ||
               title != null || examiner != null || reviewer != null ||
               startDateFrom != null || startDateTo != null ||
               endDateFrom != null || endDateTo != null ||
               submittedDateFrom != null || submittedDateTo != null ||
               preferredLang != null || comment != null ||
               alumniParticipation != null || requirementMet != null ||
               registrationEmailSent != null || submissionEmailSent != null || deadlineEmailSent != null;
    }
}
