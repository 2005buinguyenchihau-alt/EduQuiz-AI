package com.exam.aiquiz.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "practice_session_questions", uniqueConstraints = {
    @UniqueConstraint(name = "uk_practice_session_question_order", columnNames = {"session_id", "question_order"}),
    @UniqueConstraint(name = "uk_practice_session_question", columnNames = {"session_id", "question_id"})
}, indexes = {
    @Index(name = "idx_practice_question_session", columnList = "session_id"),
    @Index(name = "idx_practice_question_question", columnList = "question_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"session", "question"})
public class PracticeSessionQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    private PracticeSession session;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @Column(name = "question_order", nullable = false)
    private Integer questionOrder;
}
