package com.exam.aiquiz.specification;

import com.exam.aiquiz.dto.QuestionFilterDTO;
import com.exam.aiquiz.entity.Question;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public class QuestionSpecification {

    public static Specification<Question> filter(QuestionFilterDTO filter, Long teacherId) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // 1. BẮT BUỘC: Giới hạn theo giảng viên sở hữu (IDOR protection)
            predicates.add(cb.equal(root.get("createdBy").get("id"), teacherId));

            if (filter == null) {
                return cb.and(predicates.toArray(new Predicate[0]));
            }

            // 2. Lọc theo Môn học
            if (filter.getSubjectId() != null) {
                predicates.add(cb.equal(root.get("subject").get("id"), filter.getSubjectId()));
            }

            // 3. Lọc theo Chương mục
            if (filter.getChapterId() != null) {
                predicates.add(cb.equal(root.get("chapter").get("id"), filter.getChapterId()));
            }

            // 4. Lọc theo Loại câu hỏi
            if (filter.getQuestionType() != null) {
                predicates.add(cb.equal(root.get("questionType"), filter.getQuestionType()));
            }

            // 5. Lọc theo Độ khó
            if (filter.getDifficultyLevel() != null) {
                predicates.add(cb.equal(root.get("difficultyLevel"), filter.getDifficultyLevel()));
            }

            // 6. Lọc theo Trạng thái hoạt động
            if (filter.getIsActive() != null) {
                predicates.add(cb.equal(root.get("isActive"), filter.getIsActive()));
            }

            // 7. Tìm kiếm theo Từ khóa (nội dung câu hỏi)
            if (filter.getKeyword() != null && !filter.getKeyword().trim().isEmpty()) {
                String pattern = "%" + filter.getKeyword().trim().toLowerCase() + "%";
                predicates.add(cb.like(cb.lower(root.get("content")), pattern));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
