package com.exam.aiquiz.specification;

import com.exam.aiquiz.dto.ExamFilterDTO;
import com.exam.aiquiz.entity.Exam;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public class ExamSpecification {

    public static Specification<Exam> filter(ExamFilterDTO filter, Long teacherId) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // 1. Giới hạn theo giảng viên sở hữu (chống IDOR)
            predicates.add(cb.equal(root.get("createdBy").get("id"), teacherId));

            if (filter == null) {
                return cb.and(predicates.toArray(new Predicate[0]));
            }

            // 2. Lọc theo Môn học
            if (filter.getSubjectId() != null) {
                predicates.add(cb.equal(root.get("subject").get("id"), filter.getSubjectId()));
            }

            // 3. Lọc theo Trạng thái đề thi (DRAFT, PUBLISHED, CLOSED)
            if (filter.getStatus() != null) {
                predicates.add(cb.equal(root.get("status"), filter.getStatus()));
            }

            // 4. Tìm kiếm theo từ khóa trong Tiêu đề hoặc Mô tả
            if (filter.getKeyword() != null && !filter.getKeyword().trim().isEmpty()) {
                String pattern = "%" + filter.getKeyword().trim().toLowerCase() + "%";
                Predicate titleLike = cb.like(cb.lower(root.get("title")), pattern);
                Predicate descLike = cb.like(cb.lower(root.get("description")), pattern);
                predicates.add(cb.or(titleLike, descLike));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
