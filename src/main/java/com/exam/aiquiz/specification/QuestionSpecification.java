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

            String scope = (filter != null && filter.getBankScope() != null && !filter.getBankScope().isBlank())
                    ? filter.getBankScope().trim().toUpperCase()
                    : "MINE";

            if ("SHARED".equals(scope)) {
                // Kho dùng chung: chỉ hiển thị câu hỏi được chia sẻ và đang hoạt động
                predicates.add(cb.isTrue(root.get("isShared")));
                predicates.add(cb.isTrue(root.get("isActive")));
            } else if (filter != null && filter.isIncludeSharedBank()) {
                // Kết hợp kho cá nhân và kho dùng chung đang hoạt động
                if (teacherId != null) {
                    Predicate ownPredicate = cb.equal(root.get("createdBy").get("id"), teacherId);
                    Predicate sharedPredicate = cb.and(
                            cb.isTrue(root.get("isShared")),
                            cb.isTrue(root.get("isActive"))
                    );
                    predicates.add(cb.or(ownPredicate, sharedPredicate));
                } else {
                    predicates.add(cb.and(cb.isTrue(root.get("isShared")), cb.isTrue(root.get("isActive"))));
                }
            } else {
                // Kho của tôi (mặc định): BẮT BUỘC giới hạn theo giảng viên sở hữu (IDOR protection)
                if (teacherId == null) {
                    predicates.add(cb.disjunction());
                } else {
                    predicates.add(cb.equal(root.get("createdBy").get("id"), teacherId));
                }
            }

            if (filter == null) {
                return cb.and(predicates.toArray(new Predicate[0]));
            }

            // Lọc theo Môn học
            if (filter.getSubjectId() != null) {
                predicates.add(cb.equal(root.get("subject").get("id"), filter.getSubjectId()));
            }

            // Lọc theo Chương mục
            if (filter.getChapterId() != null) {
                predicates.add(cb.equal(root.get("chapter").get("id"), filter.getChapterId()));
            }

            // Lọc theo Loại câu hỏi
            if (filter.getQuestionType() != null) {
                predicates.add(cb.equal(root.get("questionType"), filter.getQuestionType()));
            }

            // Lọc theo Độ khó
            if (filter.getDifficultyLevel() != null) {
                predicates.add(cb.equal(root.get("difficultyLevel"), filter.getDifficultyLevel()));
            }

            // Lọc theo Trạng thái hoạt động (kho dùng chung luôn bắt buộc isActive = true)
            if (filter.getIsActive() != null && !"SHARED".equals(scope)) {
                predicates.add(cb.equal(root.get("isActive"), filter.getIsActive()));
            }

            // Lọc theo Nguồn AI
            if (filter.getIsAiGenerated() != null) {
                predicates.add(cb.equal(root.get("isAiGenerated"), filter.getIsAiGenerated()));
            }

            // Lọc theo Trạng thái chia sẻ (kho dùng chung luôn bắt buộc isShared = true)
            if (filter.getIsShared() != null && !"SHARED".equals(scope)) {
                predicates.add(cb.equal(root.get("isShared"), filter.getIsShared()));
            }

            // Tìm kiếm theo Từ khóa (nội dung câu hỏi)
            if (filter.getKeyword() != null && !filter.getKeyword().trim().isEmpty()) {
                String pattern = "%" + filter.getKeyword().trim().toLowerCase() + "%";
                predicates.add(cb.like(cb.lower(root.get("content")), pattern));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
