package com.abhay.lms.entity.learning;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "courses",
        indexes = {
                @Index(name = "idx_course_slug", columnList = "slug"),
                @Index(name = "idx_course_primary_keyword", columnList = "primaryKeyword"),
                @Index(name = "idx_course_active", columnList = "isActive"),
                @Index(name = "idx_course_featured", columnList = "isFeatured"),
                @Index(name = "idx_course_level", columnList = "level"),
                @Index(name = "idx_course_title", columnList = "title"),
                @Index(name = "idx_course_creator_id", columnList = "creator_id"),
                @Index(name = "idx_course_status", columnList = "course_status")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CourseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, unique = true, length = 250)
    private String slug;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(columnDefinition = "TEXT")
    private String shortDescription;

    @Column(length = 50)
    private String level;

    @Column(length = 100)
    private String language;

    @Column(length = 100)
    private String duration;

    @Column(length = 1000)
    private String icon;

    @Column(length = 1000)
    private String thumbnail;

    @Column(length = 1000)
    private String bannerImage;

    @Column(length = 1000)
    private String backgroundImage;

    @Builder.Default
    @Column(nullable = false, columnDefinition = "boolean default true")
    private Boolean isActive = true;

    @Builder.Default
    private Boolean isFeatured = false;

    @Column(length = 70)
    private String metaTitle;

    @Column(length = 320)
    private String metaDescription;

    @Column(columnDefinition = "TEXT")
    private String metaKeywords;

    @Column(length = 1000)
    private String canonicalUrl;

    @Column(length = 300)
    private String primaryKeyword;

    @Column(columnDefinition = "TEXT")
    private String secondaryKeywords;

    @Column(columnDefinition = "TEXT")
    private String focusKeywords;

    @Column(length = 100)
    @Builder.Default
    private String robots = "index, follow";

    @Column(length = 200)
    private String author;

    @Column(length = 200)
    private String seoCategory;

    @Column(columnDefinition = "TEXT")
    private String seoTags;

    @Column(length = 150)
    private String ogTitle;

    @Column(length = 500)
    private String ogDescription;

    @Column(length = 1000)
    private String ogImage;

    @Column(length = 1000)
    private String ogUrl;

    @Builder.Default
    private String ogType = "website";

    @Column(length = 150)
    private String twitterTitle;

    @Column(length = 500)
    private String twitterDescription;

    @Column(length = 1000)
    private String twitterImage;

    @Builder.Default
    private String twitterCard = "summary_large_image";

    @Column(columnDefinition = "TEXT")
    private String schemaMarkup;

    @Column(columnDefinition = "TEXT")
    private String faqSchema;

    @Column(columnDefinition = "TEXT")
    private String breadcrumbSchema;

    @Column(length = 1000)
    private String youtubeVideoUrl;

    @Column(length = 1000)
    private String previewVideoUrl;

    @Column(columnDefinition = "TEXT")
    private String learningOutcomes;

    @Column(columnDefinition = "TEXT")
    private String prerequisites;

    @Column(columnDefinition = "TEXT")
    private String targetAudience;

    @Column(columnDefinition = "TEXT")
    private String courseHighlights;

    @Column(columnDefinition = "TEXT")
    private String careerOpportunities;

    @Column(columnDefinition = "TEXT")
    private String searchIntent;

    @Column(columnDefinition = "TEXT")
    private String semanticKeywords;

    @Column(columnDefinition = "TEXT")
    private String relatedTopics;

    @Column(columnDefinition = "TEXT")
    private String searchSynonyms;

    @Column(columnDefinition = "TEXT")
    private String faqContent;

    @Column(columnDefinition = "TEXT")
    private String customHeadScript;

    @Column(columnDefinition = "TEXT")
    private String customBodyScript;

    @Builder.Default
    private Long totalViews = 0L;

    @Builder.Default
    private Long totalClicks = 0L;

    @Builder.Default
    private Double ctr = 0.0;

    @Builder.Default
    private Integer seoScore = 0;

    @Builder.Default
    private Boolean isPublished = false;

    @Column(name = "creator_id")
    private Long creatorId;

    @Column(name = "creator_email", length = 255)
    private String creatorEmail;

    @Column(name = "instructor_name", length = 200)
    private String instructorName;

    @Enumerated(EnumType.STRING)
    @Column(name = "course_status", nullable = false, length = 32)
    @Builder.Default
    private CourseStatus courseStatus = CourseStatus.DRAFT;

    @Enumerated(EnumType.STRING)
    @Column(name = "visibility", nullable = false, length = 24)
    @Builder.Default
    private CourseVisibility visibility = CourseVisibility.PUBLIC;

    @Enumerated(EnumType.STRING)
    @Column(name = "enrollment_mode", nullable = false, length = 24)
    @Builder.Default
    private EnrollmentMode enrollmentMode = EnrollmentMode.OPEN;

    @Column(name = "start_date")
    private LocalDateTime startDate;

    @Column(name = "end_date")
    private LocalDateTime endDate;

    @Column(name = "enrollment_limit")
    private Integer enrollmentLimit;

    @Builder.Default
    @Column(name = "certificate_enabled", nullable = false)
    private Boolean certificateEnabled = true;

    @Column(name = "certificate_template_id")
    private Long certificateTemplateId;

    @Enumerated(EnumType.STRING)
    @Column(name = "completion_criteria", nullable = false, length = 32)
    @Builder.Default
    private CompletionCriteria completionCriteria = CompletionCriteria.ALL_LESSONS;

    @Builder.Default
    @Column(name = "min_completion_percent", nullable = false)
    private Integer minCompletionPercent = 100;

    @Column(name = "scheduled_publish_at")
    private LocalDateTime scheduledPublishAt;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Column(name = "archived_at")
    private LocalDateTime archivedAt;

    @Column(name = "approved_by_id")
    private Long approvedById;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    @Builder.Default
    @Column(name = "version_number", nullable = false)
    private Integer versionNumber = 1;

    @Builder.Default
    private Boolean allowIndexing = true;

    @Builder.Default
    private Boolean showInSearch = true;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    @ToString.Exclude
    private CategoryEntity category;

    @OneToMany(
            mappedBy = "course",
            cascade = CascadeType.ALL,
            fetch = FetchType.LAZY
    )
    @Builder.Default
    @ToString.Exclude
    private List<ModuleEntity> modules = new ArrayList<>();
}
