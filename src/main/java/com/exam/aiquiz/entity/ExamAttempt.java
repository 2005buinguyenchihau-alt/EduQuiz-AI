package com.exam.aiquiz.entity;

import com.exam.aiquiz.enums.AttemptStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "exam_attempts", uniqueConstraints = {
    @UniqueConstraint(name = "uk_attempt_exam_student_lock", columnNames = {"attempt_lock_key"})
}, indexes = {
    @Index(name = "idx_attempt_exam", columnList = "exam_id"),
    @Index(name = "idx_attempt_student", columnList = "student_id"),
    @Index(name = "idx_attempt_exam_student", columnList = "exam_id, student_id"),
    @Index(name = "idx_attempt_variant", columnList = "variant_id"),
    @Index(name = "idx_attempt_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"exam", "variant", "student", "answers"})
public class ExamAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_id", nullable = false)
    private Exam exam;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "variant_id")
    private ExamVariant variant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "total_score", nullable = false)
    @Builder.Default
    private Double totalScore = 0.0;

    @Column(name = "correct_count", nullable = false)
    @Builder.Default
    private Integer correctCount = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private AttemptStatus status = AttemptStatus.IN_PROGRESS;

    @Column(name = "attempt_lock_key", length = 80)
    private String attemptLockKey;

    @Column(name = "violation_count", columnDefinition = "integer default 0")
    @Builder.Default
    private Integer violationCount = 0;

    @OneToMany(mappedBy = "attempt", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<AttemptAnswer> answers = new ArrayList<>();

    public void addAnswer(AttemptAnswer answer) {
        answers.add(answer);
        answer.setAttempt(this);
    }

    public void removeAnswer(AttemptAnswer answer) {
        answers.remove(answer);
        answer.setAttempt(null);
    }

    @PrePersist
    protected void onCreate() {
        if (this.startedAt == null) {
            this.startedAt = LocalDateTime.now();
        }
        if (this.status == null) {
            this.status = AttemptStatus.IN_PROGRESS;
        }
        if (this.totalScore == null) {
            this.totalScore = 0.0;
        }
        if (this.correctCount == null) {
            this.correctCount = 0;
        }
        if (this.violationCount == null) {
            this.violationCount = 0;
        }
    }
}
