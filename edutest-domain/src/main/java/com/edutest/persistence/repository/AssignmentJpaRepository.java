package com.edutest.persistence.repository;

import com.edutest.persistence.entity.assignment.AssignmentEntity;
import com.edutest.persistence.entity.test.TestEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository interface for AssignmentEntity.
 * Works with database entities directly.
 */
@Repository
public interface AssignmentJpaRepository extends JpaRepository<AssignmentEntity, Long> {

    // JPQL override so @SQLRestriction("deleted_at IS NULL") applies to fetch-by-id as well
    // (find() by primary key bypasses it). Soft-deleted assignments stay hidden everywhere.
    @Query("SELECT a FROM AssignmentEntity a WHERE a.id = :id")
    Optional<AssignmentEntity> findById(@Param("id") Long id);

    List<AssignmentEntity> findByTestEntity(TestEntity testEntity);

    List<AssignmentEntity> findByTestEntityOrderByOrderNumber(TestEntity testEntity);

    List<AssignmentEntity> findByTestEntityIdOrderByOrderNumber(Long testId);

    @Query("SELECT a FROM AssignmentEntity a WHERE a.testEntity.id = :testId AND a.orderNumber = :orderNumber")
    Optional<AssignmentEntity> findByTestIdAndOrderNumber(@Param("testId") Long testId, @Param("orderNumber") Integer orderNumber);

    @Query("SELECT DISTINCT a FROM AssignmentEntity a LEFT JOIN FETCH a.testEntity WHERE a.id = :id")
    Optional<AssignmentEntity> findByIdWithDetails(@Param("id") Long id);

    @Query("SELECT a FROM AssignmentEntity a WHERE a.title ILIKE %:search% OR a.description ILIKE %:search%")
    Page<AssignmentEntity> findByTitleOrDescriptionContaining(@Param("search") String searchTerm, Pageable pageable);

    boolean existsByTestEntityIdAndOrderNumber(Long testId, Integer orderNumber);

    boolean existsByTestEntityIdAndTitle(Long testId, String title);

    void deleteByTestEntityId(Long testId);

    long countByTestEntityId(Long testId);

    @Query("SELECT SUM(a.points) FROM AssignmentEntity a WHERE a.testEntity.id = :testId")
    Float sumPointsByTestId(@Param("testId") Long testId);

    @Query("SELECT MAX(a.orderNumber) FROM AssignmentEntity a WHERE a.testEntity.id = :testId")
    Integer getMaxOrderNumberByTestId(@Param("testId") Long testId);

    @Query("SELECT a FROM AssignmentEntity a WHERE TYPE(a) = :entityClass")
    List<AssignmentEntity> findByType(@Param("entityClass") Class<? extends AssignmentEntity> entityClass);

    @Query("SELECT a FROM AssignmentEntity a WHERE TYPE(a) = :entityClass")
    Page<AssignmentEntity> findByType(@Param("entityClass") Class<? extends AssignmentEntity> entityClass, Pageable pageable);

    @Query("SELECT COUNT(a) FROM AssignmentEntity a WHERE TYPE(a) = :entityClass")
    long countByType(@Param("entityClass") Class<? extends AssignmentEntity> entityClass);
}


