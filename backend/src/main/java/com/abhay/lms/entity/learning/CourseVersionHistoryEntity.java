package com.abhay.lms.entity.learning;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "course_version_history",
        indexes = {
                @Index(name = "idx_cvh_course_id", columnList = "course_id"),
                @Index(name = "idx_cvh_version", columnList = "version_number")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CourseVersionHistoryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "course_id", nullable = false)
    private Long courseId;

    @Column(name = "version_number", nullable = false)
    private Integer versionNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_snapshot", nullable = false, length = 32)
    private CourseStatus statusSnapshot;

    @Column(name = "edited_by_id")
    private Long editedById;

    @Column(name = "edited_by_name", length = 200)
    private String editedByName;

    @Column(name = "change_summary", columnDefinition = "TEXT")
    private String changeSummary;

    @Column(name = "snapshot_json", columnDefinition = "TEXT")
    private String snapshotJson;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
