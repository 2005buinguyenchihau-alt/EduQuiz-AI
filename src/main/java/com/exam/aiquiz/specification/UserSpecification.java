package com.exam.aiquiz.specification;

import com.exam.aiquiz.dto.UserFilterDTO;
import com.exam.aiquiz.entity.User;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public class UserSpecification {

    public static Specification<User> filter(UserFilterDTO filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (filter == null) {
                return cb.conjunction();
            }

            // 1. Lọc theo Vai trò (ROLE_ADMIN, ROLE_TEACHER, ROLE_STUDENT)
            if (filter.getRoleName() != null) {
                predicates.add(cb.equal(root.get("role").get("name"), filter.getRoleName()));
            }

            // 2. Lọc theo Trạng thái (ACTIVE, LOCKED)
            if (filter.getStatus() != null) {
                predicates.add(cb.equal(root.get("status"), filter.getStatus()));
            }

            // 3. Tìm kiếm theo từ khóa (username, fullName, email)
            if (filter.getKeyword() != null && !filter.getKeyword().trim().isEmpty()) {
                String pattern = "%" + filter.getKeyword().trim().toLowerCase() + "%";
                Predicate usernameLike = cb.like(cb.lower(root.get("username")), pattern);
                Predicate fullNameLike = cb.like(cb.lower(root.get("fullName")), pattern);
                Predicate emailLike = cb.like(cb.lower(root.get("email")), pattern);
                predicates.add(cb.or(usernameLike, fullNameLike, emailLike));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
