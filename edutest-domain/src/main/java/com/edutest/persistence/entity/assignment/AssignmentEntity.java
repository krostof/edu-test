package com.edutest.persistence.entity.assignment;

import com.edutest.persistence.entity.common.BaseEntity;
import com.edutest.persistence.entity.test.TestEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

import java.time.LocalDateTime;

@Entity
@Table(name = "assignments")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "assignment_type", discriminatorType = DiscriminatorType.STRING)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public abstract class AssignmentEntity extends BaseEntity {

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "description", length = 2000)
    private String description;

    @Column(name = "order_number", nullable = false)
    private Integer orderNumber;

    @Column(name = "points", nullable = false)
    private Float points;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "test_id", nullable = false)
    private TestEntity testEntity;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    public abstract AssignmentType getType();

    public abstract boolean isValidAnswer(String answer);

    public abstract float calculateScore(String answer);
}
