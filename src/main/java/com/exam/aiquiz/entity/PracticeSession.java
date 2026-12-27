package com.exam.aiquiz.entity;

import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.PracticeStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "practice_sessions", indexes = {
    @Index(name = "idx_practice_session_student", columnList = "student_id"),
    @Index(name = "idx_practice_session_subject", columnList = "subject_id"),
    @Index(name = "idx_practice_session_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"student", "subject", "questions", "answers"})
public class PracticeSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty_filter", length = 20)
    private DifficultyLevel difficultyFilter;

    @Column(name = "total_questions", nullable = false)
    @Builder.Default
    private Integer totalQuestions = 0;

    @Column(name = "correct_count", nullable = false)
    @Builder.Default
    private Integer correctCount = 0;

    @Column(name = "score", nullable = false)
    @Builder.Default
    private Double score = 0.0;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private PracticeStatus status = PracticeStatus.IN_PROGRESS;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PracticeSessionQuestion> questions = new ArrayList<>();

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PracticeSessionAnswer> answers = new ArrayList<>();

    public void addQuestion(PracticeSessionQuestion item) {
        questions.add(item);
        item.setSession(this);
    }

    public void addAnswer(PracticeSessionAnswer answer) {
        answers.add(answer);
        answer.setSession(this);
    }

    @PrePersist
    protected void onCreate() {
        if (this.startedAt == null) {
            this.startedAt = LocalDateTime.now();
        }
        if (this.status == null) {
            this.status = PracticeStatus.IN_PROGRESS;
        }
        if (this.totalQuestions == null) {
            this.totalQuestions = 0;
        }
        if (this.correctCount == null) {
            this.correctCount = 0;
        }
        if (this.score == null) {
            this.score = 0.0;
        }
    }
}
