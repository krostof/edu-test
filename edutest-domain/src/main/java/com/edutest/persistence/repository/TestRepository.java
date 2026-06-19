package com.edutest.persistence.repository;

import com.edutest.persistence.entity.test.TestEntity;
import com.edutest.persistence.entity.user.UserEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * JPA repository interface for TestEntity.
 * Returns entity types that should be mapped to domain models in the service layer.
 */
@Repository
public interface TestRepository extends JpaRepository<TestEntity, Long> {

    @Query("SELECT t FROM TestEntity t WHERE t.id = :id")
    Optional<TestEntity> findById(@Param("id") Long id);

    List<TestEntity> findAll();

    Page<TestEntity> findAll(Pageable pageable);

    List<TestEntity> findByCreatedBy(UserEntity createdBy);

    Page<TestEntity> findByCreatedBy(UserEntity createdBy, Pageable pageable);

    @Query("SELECT t FROM TestEntity t WHERE t.startDate <= CURRENT_TIMESTAMP AND t.endDate >= CURRENT_TIMESTAMP")
    List<TestEntity> findActiveTests();

    @Query("SELECT t FROM TestEntity t WHERE t.startDate > CURRENT_TIMESTAMP")
    List<TestEntity> findUpcomingTests();

    @Query("SELECT t FROM TestEntity t WHERE t.endDate < CURRENT_TIMESTAMP")
    List<TestEntity> findExpiredTests();

    @Query("SELECT t FROM TestEntity t WHERE t.startDate >= :startDate AND t.endDate <= :endDate")
    List<TestEntity> findTestsByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query(value = "SELECT DISTINCT t.* FROM tests t " +
            "JOIN test_groups tg ON t.id = tg.test_id " +
            "JOIN student_groups sg ON tg.group_id = sg.id " +
            "JOIN users u ON u.student_group_id = sg.id " +
            "WHERE u.id = :studentId " +
            "AND t.deleted_at IS NULL " +
            "AND t.start_date <= CURRENT_TIMESTAMP " +
            "AND t.end_date >= CURRENT_TIMESTAMP", nativeQuery = true)
    List<TestEntity> findAvailableTestsForStudent(@Param("studentId") Long studentId);

    @Query(value = "SELECT DISTINCT t.* FROM tests t " +
            "JOIN test_groups tg ON t.id = tg.test_id " +
            "JOIN student_groups sg ON tg.group_id = sg.id " +
            "JOIN users u ON u.student_group_id = sg.id " +
            "WHERE u.id = :studentId " +
            "AND t.deleted_at IS NULL " +
            "ORDER BY t.start_date DESC", nativeQuery = true)
    List<TestEntity> findAllTestsForStudent(@Param("studentId") Long studentId);

    @Query("SELECT t FROM TestEntity t JOIN t.assignedGroups g WHERE g.id = :groupId")
    List<TestEntity> findTestsByGroupId(@Param("groupId") Long groupId);

    @Query("SELECT t FROM TestEntity t WHERE LOWER(t.title) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR LOWER(t.description) LIKE LOWER(CONCAT('%', :searchTerm, '%'))")
    Page<TestEntity> findByTitleOrDescriptionContaining(@Param("searchTerm") String searchTerm, Pageable pageable);

    boolean existsById(Long id);

    boolean existsByTitleAndCreatedBy(String title, UserEntity createdBy);

    void deleteById(Long id);

    // Soft-delete restore support. Native SQL bypasses @SQLRestriction so these can see/restore
    // deleted tests (every JPQL/find path hides them).
    @Query(value = "SELECT * FROM tests WHERE deleted_at IS NOT NULL", nativeQuery = true)
    List<TestEntity> findAllDeleted();

    @Query(value = "SELECT * FROM tests WHERE id = :id AND deleted_at IS NOT NULL", nativeQuery = true)
    Optional<TestEntity> findDeletedById(@Param("id") Long id);

    @Modifying
    @Query(value = "UPDATE tests SET deleted_at = NULL WHERE id = :id", nativeQuery = true)
    void restoreById(@Param("id") Long id);

    long count();

    long countByCreatedBy(UserEntity createdBy);
}