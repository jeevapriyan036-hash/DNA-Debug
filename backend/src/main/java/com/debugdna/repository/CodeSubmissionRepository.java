package com.debugdna.repository;

import com.debugdna.entity.CodeSubmission;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CodeSubmissionRepository extends JpaRepository<CodeSubmission, Long> {
    List<CodeSubmission> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<CodeSubmission> findByIdAndUserId(Long id, Long userId);
}
