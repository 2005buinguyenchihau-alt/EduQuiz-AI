package com.exam.aiquiz.entity;

import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.QuestionType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "questions", indexes = {
    @Index(name = "idx_question_subject", columnList = "subject_id"),
    @Index(name = "idx_question_chapter", columnList = "chapter_id"),
    @Index(name = "idx_question_creator", columnList = "created_by"),
    @Index(name = "idx_question_type", columnList = "question_type"),
    @Index(name = "idx_question_difficulty", columnList = "difficulty_level"),
    @Index(name = "idx_question_active", columnList = "is_active"),
    @Index(name = "idx_question_shared", columnList = "is_shared")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"subject", "chapter", "createdBy", "options"})
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "question_type", nullable = false, length = 30)
    @Builder.Default
    private QuestionType questionType = QuestionType.SINGLE_CHOICE;

    @Column(name = "content", columnDefinition = "TEXT", nullable = false)
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty_level", nullable = false, length = 20)
    private DifficultyLevel difficultyLevel;

    @Column(name = "explanation", columnDefinition = "TEXT")
    private String explanation;

    @Column(name = "is_ai_generated", nullable = false)
    @Builder.Default
    private boolean isAiGenerated = false;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean isActive = true;

    @Column(name = "is_shared", nullable = false, columnDefinition = "boolean default false")
    @Builder.Default
    private boolean isShared = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chapter_id", nullable = false)
    private Chapter chapter;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<QuestionOption> options = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public void addOption(QuestionOption option) {
        options.add(option);
        option.setQuestion(this);
    }

    public void removeOption(QuestionOption option) {
        options.remove(option);
        option.setQuestion(null);
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.questionType == null) {
            this.questionType = QuestionType.SINGLE_CHOICE;
        }
        syncAndValidateSubject();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
        syncAndValidateSubject();
    }

    private void syncAndValidateSubject() {
        if (this.chapter != null) {
            try {
                Subject chapterSubject = this.chapter.getSubject();
                if (chapterSubject != null) {
                    if (this.subject == null) {
                        this.subject = chapterSubject;
                    } else {
                        Long currentSubId = this.subject.getId();
                        Long chapterSubId = chapterSubject.getId();
                        if (currentSubId != null && chapterSubId != null && !currentSubId.equals(chapterSubId)) {
                            throw new IllegalStateException("Lệch dữ liệu: Chương ID " + this.chapter.getId()
                                    + " thuộc môn ID " + chapterSubId
                                    + ", nhưng câu hỏi lại liên kết với môn ID " + currentSubId);
                        }
                    }
                }
            } catch (IllegalStateException e) {
                throw e;
            } catch (Exception ignored) {
                // Phòng vệ chống LazyInitializationException nếu gọi ngoài Hibernate session
            }
        }
    }
}
