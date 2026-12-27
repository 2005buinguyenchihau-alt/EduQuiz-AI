package com.exam.aiquiz.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "exam_variants", uniqueConstraints = {
    @UniqueConstraint(name = "uk_exam_variant_code", columnNames = {"exam_id", "variant_code"})
}, indexes = {
    @Index(name = "idx_variant_exam", columnList = "exam_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"exam", "variantQuestions"})
public class ExamVariant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_id", nullable = false)
    private Exam exam;

    @Column(name = "variant_code", nullable = false, length = 20)
    private String variantCode;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "variant", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("questionOrder ASC")
    @Builder.Default
    private List<ExamVariantQuestion> variantQuestions = new ArrayList<>();

    public void addVariantQuestion(ExamVariantQuestion evq) {
        variantQuestions.add(evq);
        evq.setVariant(this);
    }

    public void removeVariantQuestion(ExamVariantQuestion evq) {
        variantQuestions.remove(evq);
        evq.setVariant(null);
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }
}
