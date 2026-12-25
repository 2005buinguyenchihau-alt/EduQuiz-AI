package com.exam.aiquiz.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminDashboardStatsDTO {
    // 1. KPI Người dùng
    private long totalUsers;
    private long totalAdmins;
    private long totalTeachers;
    private long totalStudents;
    private long lockedUsers;

    // 2. KPI Môn học & Chương
    private long totalSubjects;
    private long totalChapters;

    // 3. KPI Ngân hàng câu hỏi
    private long totalQuestions;
    private long aiGeneratedQuestions;
    private long manualQuestions;

    // 4. KPI Đề thi & Lượt thi
    private long totalExams;
    private long totalAttempts;
}
