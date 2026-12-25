package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.ExamStatus;
import java.time.LocalDateTime;

public class AdminExamMonitorDTO {
    private Long id;
    private String title;
    private String subjectName;
    private String teacherName;
    private Integer durationMinutes;
    private Integer totalQuestions;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private ExamStatus status;
    private long inProgressCount;
    private long submittedCount;
    private long totalAttempts;

    public AdminExamMonitorDTO() {
    }

    public AdminExamMonitorDTO(
            Long id,
            String title,
            String subjectName,
            String teacherName,
            Integer durationMinutes,
            Integer totalQuestions,
            LocalDateTime startTime,
            LocalDateTime endTime,
            ExamStatus status,
            long inProgressCount,
            long submittedCount,
            long totalAttempts) {
        this.id = id;
        this.title = title;
        this.subjectName = subjectName;
        this.teacherName = teacherName;
        this.durationMinutes = durationMinutes;
        this.totalQuestions = totalQuestions;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
        this.inProgressCount = inProgressCount;
        this.submittedCount = submittedCount;
        this.totalAttempts = totalAttempts;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSubjectName() {
        return subjectName;
    }

    public void setSubjectName(String subjectName) {
        this.subjectName = subjectName;
    }

    public String getTeacherName() {
        return teacherName;
    }

    public void setTeacherName(String teacherName) {
        this.teacherName = teacherName;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(Integer durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public Integer getTotalQuestions() {
        return totalQuestions;
    }

    public void setTotalQuestions(Integer totalQuestions) {
        this.totalQuestions = totalQuestions;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public ExamStatus getStatus() {
        return status;
    }

    public void setStatus(ExamStatus status) {
        this.status = status;
    }

    public long getInProgressCount() {
        return inProgressCount;
    }

    public void setInProgressCount(long inProgressCount) {
        this.inProgressCount = inProgressCount;
    }

    public long getSubmittedCount() {
        return submittedCount;
    }

    public void setSubmittedCount(long submittedCount) {
        this.submittedCount = submittedCount;
    }

    public long getTotalAttempts() {
        return totalAttempts;
    }

    public void setTotalAttempts(long totalAttempts) {
        this.totalAttempts = totalAttempts;
    }
}
