package app.services;

import java.time.LocalDate;

/**
 * Filter criteria for thesis search
 */
public class ThesisSearchFilter {
    private String examiner;
    private String reviewer;
    private String degree;
    private String fieldOfStudy;
    private LocalDate startDateFrom;
    private LocalDate startDateTo;
    private Boolean requirementMet;
    private Boolean alumniParticipation;
    private String sortBy = "startDate";
    private boolean descending = true;
    
    // Getters and Setters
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
    
    public LocalDate getStartDateFrom() {
        return startDateFrom;
    }
    
    public void setStartDateFrom(LocalDate startDateFrom) {
        this.startDateFrom = startDateFrom;
    }
    
    public LocalDate getStartDateTo() {
        return startDateTo;
    }
    
    public void setStartDateTo(LocalDate startDateTo) {
        this.startDateTo = startDateTo;
    }
    
    public Boolean getRequirementMet() {
        return requirementMet;
    }
    
    public void setRequirementMet(Boolean requirementMet) {
        this.requirementMet = requirementMet;
    }
    
    public Boolean getAlumniParticipation() {
        return alumniParticipation;
    }
    
    public void setAlumniParticipation(Boolean alumniParticipation) {
        this.alumniParticipation = alumniParticipation;
    }
    
    public String getSortBy() {
        return sortBy;
    }
    
    public void setSortBy(String sortBy) {
        this.sortBy = sortBy;
    }
    
    public boolean isDescending() {
        return descending;
    }
    
    public void setDescending(boolean descending) {
        this.descending = descending;
    }
    
    /**
     * Check if any filters are active
     */
    public boolean hasActiveFilters() {
        return examiner != null || reviewer != null || degree != null || 
               fieldOfStudy != null || startDateFrom != null || startDateTo != null ||
               requirementMet != null || alumniParticipation != null;
    }
}
