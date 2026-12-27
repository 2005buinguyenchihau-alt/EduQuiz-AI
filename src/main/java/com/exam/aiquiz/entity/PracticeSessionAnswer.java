package com.exam.aiquiz.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "practice_session_answers", uniqueConstraints = {
    @UniqueConstraint(name = "uk_practice_answer_session_q_opt", columnNames = {"session_id", "question_id", "selected_option_id"})
}, indexes = {
    @Index(name = "idx_practice_answer_session", columnList = "session_id"),
    @Index(name = "idx_practice_answer_question", columnList = "question_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"session", "question", "selectedOption"})
public class PracticeSessionAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    private PracticeSession session;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "selected_option_id", nullable = false)
    private QuestionOption selectedOption;
}
