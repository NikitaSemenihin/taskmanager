package com.nces.taskmanager.repository.specification;

import com.nces.taskmanager.model.entity.Task;
import com.nces.taskmanager.model.entity.TaskStatus;
import jakarta.persistence.criteria.JoinType;
import org.springframework.data.jpa.domain.Specification;

public final class TaskSpecifications {

    private TaskSpecifications() {
    }

    public static Specification<Task> withAuthorAndAssignee() {
        return (root, query, criteriaBuilder) -> {
            if (query != null && Task.class.equals(query.getResultType())) {
                root.fetch("author", JoinType.INNER);
                root.fetch("assignee", JoinType.LEFT);
                query.distinct(true);
            }

            return criteriaBuilder.conjunction();
        };
    }

    public static Specification<Task> hasStatus(TaskStatus status) {
        return (root, query, criteriaBuilder) ->
                status == null ? null : criteriaBuilder.equal(root.get("status"), status);
    }

    public static Specification<Task> hasAuthorId(Long authorId) {
        return (root, query, criteriaBuilder) ->
                authorId == null ? null : criteriaBuilder.equal(root.get("author").get("id"), authorId);
    }

    public static Specification<Task> hasAssigneeId(Long assigneeId) {
        return (root, query, criteriaBuilder) ->
                assigneeId == null ? null : criteriaBuilder.equal(root.get("assignee").get("id"), assigneeId);
    }
}
