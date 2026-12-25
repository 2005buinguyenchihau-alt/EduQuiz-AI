package com.exam.aiquiz.entity;

import com.exam.aiquiz.enums.OptionLabel;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "attempt_answers", uniqueConstraints = {
    @UniqueConstraint(name = "uk_attempt_question_option", columnNames = {"attempt_id", "question_id", "selected_option_id"})
}, indexes = {
    @Index(name = "idx_answer_attempt", columnList = "attempt_id"),
    @Index(name = "idx_answer_question", columnList = "question_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"attempt", "question", "selectedOption"})
public class AttemptAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "attempt_id", nullable = false)
    private ExamAttempt attempt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "selected_option_id")
    private QuestionOption selectedOption;

    @Enumerated(EnumType.STRING)
    @Column(name = "selected_option_label", length = 10)
    private OptionLabel selectedOptionLabel;

    @Column(name = "is_correct")
    private Boolean isCorrect;

    @Column(name = "answered_at")
    private LocalDateTime answeredAt;

    /* --- SNAPSHOT AUDIT FIELDS: Protects historical attempts when question is edited later --- */
    @Column(name = "question_content_snapshot", columnDefinition = "TEXT")
    private String questionContentSnapshot;

    @Column(name = "selected_option_content_snapshot", columnDefinition = "TEXT")
    private String selectedOptionContentSnapshot;

    @Enumerated(EnumType.STRING)
    @Column(name = "correct_option_label_snapshot", length = 10)
    private OptionLabel correctOptionLabelSnapshot;

    @PrePersist
    @PreUpdate
    protected void onSave() {
        if (this.answeredAt == null && this.selectedOption != null) {
            this.answeredAt = LocalDateTime.now();
        }
    }
}
