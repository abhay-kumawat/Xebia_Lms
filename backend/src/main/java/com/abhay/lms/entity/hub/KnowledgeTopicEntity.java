package com.abhay.lms.entity.hub;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "topic_nodes",
        indexes = {
                @Index(name = "idx_tn_course_id", columnList = "course_id"),
                @Index(name = "idx_tn_slug", columnList = "slug")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KnowledgeTopicEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "course_id")
    private Long courseId;

    @Column(name = "module_id")
    private Long moduleId;

    @Column(name = "lesson_id")
    private Long lessonId;

    @Column(name = "quiz_id")
    private Long quizId;

    @Column(nullable = false, length = 220)
    private String title;

    @Column(nullable = false, unique = true, length = 240)
    private String slug;

    @Column(name = "category_name", length = 120)
    private String categoryName;

    @Column(name = "skill_tag", length = 120)
    private String skillTag;

    @Column(columnDefinition = "TEXT")
    private String summary;

    @Column(name = "order_index", nullable = false)
    @Builder.Default
    private Integer orderIndex = 0;

    @Column(name = "created_by_id")
    private Long createdById;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
