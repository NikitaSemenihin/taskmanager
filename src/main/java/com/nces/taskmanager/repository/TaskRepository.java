package com.nces.taskmanager.repository;

import com.nces.taskmanager.model.entity.Task;
import com.nces.taskmanager.model.entity.TaskStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {

    @EntityGraph(attributePaths = {"author", "assignee"})
    Optional<Task> findWithUsersById(Long id);

    @EntityGraph(attributePaths = {"author", "assignee"})
    List<Task> findAllByStatus(TaskStatus status);

    @EntityGraph(attributePaths = {"author", "assignee"})
    List<Task> findAllByAuthorId(Long authorId);

    @EntityGraph(attributePaths = {"author", "assignee"})
    List<Task> findAllByAssigneeId(Long assigneeId);

    boolean existsByIdAndAuthorId(Long taskId, Long authorId);
}
