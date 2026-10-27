package com.exam.aiquiz.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "exam_questions", uniqueConstraints = {
    @UniqueConstraint(name = "uk_exam_question", columnNames = {"exam_id", "question_id"})
}, indexes = {
    @Index(name = "idx_eq_exam", columnList = "exam_id"),
    @Index(name = "idx_eq_question", columnList = "question_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"exam", "question"})
public class ExamQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_id", nullable = false)
    private Exam exam;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @Column(name = "question_order", nullable = false)
    private Integer questionOrder;

    @Column(name = "points", nullable = false)
    @Builder.Default
    private Double points = 1.0;

    public ExamQuestion(Exam exam, Question question, Integer questionOrder, Double points) {
        this.exam = exam;
        this.question = question;
        this.questionOrder = questionOrder;
        this.points = points;
    }
}
