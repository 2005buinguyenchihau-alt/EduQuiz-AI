package com.exam.aiquiz.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "exam_variant_questions", uniqueConstraints = {
    @UniqueConstraint(name = "uk_variant_question", columnNames = {"variant_id", "question_id"})
}, indexes = {
    @Index(name = "idx_evq_variant", columnList = "variant_id"),
    @Index(name = "idx_evq_question", columnList = "question_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"variant", "question"})
public class ExamVariantQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "variant_id", nullable = false)
    private ExamVariant variant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @Column(name = "question_order", nullable = false)
    private Integer questionOrder;

    @Column(name = "points", nullable = false)
    @Builder.Default
    private Double points = 1.0;

    public ExamVariantQuestion(ExamVariant variant, Question question, Integer questionOrder, Double points) {
        this.variant = variant;
        this.question = question;
        this.questionOrder = questionOrder;
        this.points = points;
    }
}
