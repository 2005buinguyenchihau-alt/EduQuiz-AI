package com.exam.aiquiz.entity;

import com.exam.aiquiz.enums.OptionLabel;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "question_options", indexes = {
    @Index(name = "idx_option_question", columnList = "question_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"question"})
public class QuestionOption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "option_label", nullable = false, length = 10)
    private OptionLabel optionLabel;

    @Column(name = "content", columnDefinition = "TEXT", nullable = false)
    private String content;

    @Column(name = "is_correct", nullable = false)
    @Builder.Default
    private boolean isCorrect = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    public QuestionOption(OptionLabel optionLabel, String content, boolean isCorrect) {
        this.optionLabel = optionLabel;
        this.content = content;
        this.isCorrect = isCorrect;
    }
}
