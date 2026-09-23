package app.services;

import java.time.LocalDate;

/**
 * Filter criteria for thesis queries
 * Used to build dynamic WHERE clauses for database-level filtering
 */
public class FilterCriteria {
    // Student filters
    private String studentId;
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
    private Boolean certificateIssued;
    private Boolean isExternalThesis;
    
    // New thesis fields
    private String researchGroup;
    private LocalDate extension1From;
    private LocalDate extension1To;
    private LocalDate extension2From;
    private LocalDate extension2To;
    private LocalDate firstReviewDeadlineFrom;
    private LocalDate firstReviewDeadlineTo;
    private LocalDate firstReviewReceivedDateFrom;
    private LocalDate firstReviewReceivedDateTo;
    private LocalDate defenseDateFrom;
    private LocalDate defenseDateTo;
    private LocalDate degreeCompletionDateFrom;
    private LocalDate degreeCompletionDateTo;
    private LocalDate certificateIssueDateFrom;
    private LocalDate certificateIssueDateTo;
    private String formVersion;
    
    // Dashboard status filters
    // thesisStatus: "active", "under_review", "completed"
    private String thesisStatus;
    // deadlineStatus: "upcoming", "overdue"
    private String deadlineStatus;
    // pendingEmailType: "registration", "submission", "deadline", "any"
    // Applies the same eligibility rules used by the Dashboard counters.
    private String pendingEmailType;
    // anyPendingEmail: true = show theses with ANY pending email
    // Kept for compatibility with existing callers; prefer pendingEmailType="any".
    private Boolean anyPendingEmail;
    
    // Getters and setters
    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }
    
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
    
    public Boolean getCertificateIssued() { return certificateIssued; }
    public void setCertificateIssued(Boolean certificateIssued) { this.certificateIssued = certificateIssued; }
    
    public String getResearchGroup() { return researchGroup; }
    public void setResearchGroup(String researchGroup) { this.researchGroup = researchGroup; }
    
    public LocalDate getExtension1From() { return extension1From; }
    public void setExtension1From(LocalDate extension1From) { this.extension1From = extension1From; }
    
    public LocalDate getExtension1To() { return extension1To; }
    public void setExtension1To(LocalDate extension1To) { this.extension1To = extension1To; }
    
    public LocalDate getExtension2From() { return extension2From; }
    public void setExtension2From(LocalDate extension2From) { this.extension2From = extension2From; }
    
    public LocalDate getExtension2To() { return extension2To; }
    public void setExtension2To(LocalDate extension2To) { this.extension2To = extension2To; }
    
    public LocalDate getFirstReviewDeadlineFrom() { return firstReviewDeadlineFrom; }
    public void setFirstReviewDeadlineFrom(LocalDate firstReviewDeadlineFrom) { this.firstReviewDeadlineFrom = firstReviewDeadlineFrom; }
    
    public LocalDate getFirstReviewDeadlineTo() { return firstReviewDeadlineTo; }
    public void setFirstReviewDeadlineTo(LocalDate firstReviewDeadlineTo) { this.firstReviewDeadlineTo = firstReviewDeadlineTo; }
    
    public LocalDate getFirstReviewReceivedDateFrom() { return firstReviewReceivedDateFrom; }
    public void setFirstReviewReceivedDateFrom(LocalDate firstReviewReceivedDateFrom) { this.firstReviewReceivedDateFrom = firstReviewReceivedDateFrom; }
    
    public LocalDate getFirstReviewReceivedDateTo() { return firstReviewReceivedDateTo; }
    public void setFirstReviewReceivedDateTo(LocalDate firstReviewReceivedDateTo) { this.firstReviewReceivedDateTo = firstReviewReceivedDateTo; }
    
    public LocalDate getDefenseDateFrom() { return defenseDateFrom; }
    public void setDefenseDateFrom(LocalDate defenseDateFrom) { this.defenseDateFrom = defenseDateFrom; }
    
    public LocalDate getDefenseDateTo() { return defenseDateTo; }
    public void setDefenseDateTo(LocalDate defenseDateTo) { this.defenseDateTo = defenseDateTo; }
    
    public LocalDate getDegreeCompletionDateFrom() { return degreeCompletionDateFrom; }
    public void setDegreeCompletionDateFrom(LocalDate degreeCompletionDateFrom) { this.degreeCompletionDateFrom = degreeCompletionDateFrom; }
    
    public LocalDate getDegreeCompletionDateTo() { return degreeCompletionDateTo; }
    public void setDegreeCompletionDateTo(LocalDate degreeCompletionDateTo) { this.degreeCompletionDateTo = degreeCompletionDateTo; }
    
    public LocalDate getCertificateIssueDateFrom() { return certificateIssueDateFrom; }
    public void setCertificateIssueDateFrom(LocalDate certificateIssueDateFrom) { this.certificateIssueDateFrom = certificateIssueDateFrom; }
    
    public LocalDate getCertificateIssueDateTo() { return certificateIssueDateTo; }
    public void setCertificateIssueDateTo(LocalDate certificateIssueDateTo) { this.certificateIssueDateTo = certificateIssueDateTo; }
    
    public String getFormVersion() { return formVersion; }
    public void setFormVersion(String formVersion) { this.formVersion = formVersion; }
    
    public Boolean getIsExternalThesis() { return isExternalThesis; }
    public void setIsExternalThesis(Boolean isExternalThesis) { this.isExternalThesis = isExternalThesis; }
    
    public String getThesisStatus() { return thesisStatus; }
    public void setThesisStatus(String thesisStatus) { this.thesisStatus = thesisStatus; }
    
    public String getDeadlineStatus() { return deadlineStatus; }
    public void setDeadlineStatus(String deadlineStatus) { this.deadlineStatus = deadlineStatus; }

    public String getPendingEmailType() { return pendingEmailType; }
    public void setPendingEmailType(String pendingEmailType) { this.pendingEmailType = pendingEmailType; }
    
    public Boolean getAnyPendingEmail() { return anyPendingEmail; }
    public void setAnyPendingEmail(Boolean anyPendingEmail) { this.anyPendingEmail = anyPendingEmail; }
    
    /**
     * Check if any filter is set
     */
    public boolean hasFilters() {
        return studentId != null ||
               studentName != null || studentEmail != null ||
               degree != null || fieldOfStudy != null || examRegulations != null ||
               title != null || examiner != null || reviewer != null ||
               startDateFrom != null || startDateTo != null ||
               endDateFrom != null || endDateTo != null ||
               submittedDateFrom != null || submittedDateTo != null ||
               preferredLang != null || comment != null ||
               alumniParticipation != null || requirementMet != null ||
               registrationEmailSent != null || submissionEmailSent != null || deadlineEmailSent != null ||
               certificateIssued != null || researchGroup != null ||
               extension1From != null || extension1To != null ||
               extension2From != null || extension2To != null ||
               firstReviewDeadlineFrom != null || firstReviewDeadlineTo != null ||
               firstReviewReceivedDateFrom != null || firstReviewReceivedDateTo != null ||
               defenseDateFrom != null || defenseDateTo != null ||
               degreeCompletionDateFrom != null || degreeCompletionDateTo != null ||
               certificateIssueDateFrom != null || certificateIssueDateTo != null ||
               formVersion != null || isExternalThesis != null ||
               thesisStatus != null || deadlineStatus != null || pendingEmailType != null || anyPendingEmail != null;
    }
}
