package com.abhay.lms.service;

import com.abhay.lms.cache.RedisService;
import com.abhay.lms.dto.assessment.AssessmentDtos.AssignQuizRequest;
import com.abhay.lms.dto.course.CoursePlatformDtos.*;
import com.abhay.lms.entity.auth.Role;
import com.abhay.lms.entity.learning.*;
import com.abhay.lms.exception.ResourceNotFoundException;
import com.abhay.lms.repository.*;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class CourseManagementService {

    private final CourseRepository courseRepository;
    private final CategoryRepository categoryRepository;
    private final ModuleRepository moduleRepository;
    private final CourseLessonRepository lessonRepository;
    private final LessonResourceRepository resourceRepository;
    private final CourseAssessmentLinkRepository assessmentLinkRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final QuizRepository quizRepository;
    private final AssessmentPolicyService policyService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final CourseAccessSupport accessSupport;
    private final QuizAssignmentService quizAssignmentService;
    private final RedisService redisService;

    public CourseManagementService(
            CourseRepository courseRepository,
            CategoryRepository categoryRepository,
            ModuleRepository moduleRepository,
            CourseLessonRepository lessonRepository,
            LessonResourceRepository resourceRepository,
            CourseAssessmentLinkRepository assessmentLinkRepository,
            CourseEnrollmentRepository enrollmentRepository,
            QuizRepository quizRepository,
            AssessmentPolicyService policyService,
            NotificationService notificationService,
            AuditLogService auditLogService,
            CourseAccessSupport accessSupport,
            QuizAssignmentService quizAssignmentService,
            RedisService redisService
    ) {
        this.courseRepository = courseRepository;
        this.categoryRepository = categoryRepository;
        this.moduleRepository = moduleRepository;
        this.lessonRepository = lessonRepository;
        this.resourceRepository = resourceRepository;
        this.assessmentLinkRepository = assessmentLinkRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.quizRepository = quizRepository;
        this.policyService = policyService;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
        this.accessSupport = accessSupport;
        this.quizAssignmentService = quizAssignmentService;
        this.redisService = redisService;
    }

    public List<CourseSummaryDto> listTeacherCourses(AuthenticatedUserPrincipal actor, String statusFilter) {
        activateScheduledCourses();
        List<CourseEntity> list = actor.role() == Role.ADMIN
                ? courseRepository.findAllWithCategory()
                : courseRepository.findByCreatorIdOrderByUpdatedAtDesc(actor.id());

        if (statusFilter != null && !statusFilter.isBlank() && !"ALL".equalsIgnoreCase(statusFilter)) {
            CourseStatus desired = CourseStatus.valueOf(statusFilter.trim().toUpperCase(Locale.ROOT));
            list = list.stream().filter(c -> c.getCourseStatus() == desired).toList();
        }
        return list.stream().map(c -> accessSupport.toSummaryDto(c, null)).toList();
    }

    public CourseDetailDto getCourseDetailForAuthor(Long courseId, AuthenticatedUserPrincipal actor) {
        activateScheduledCourses();
        CourseEntity course = accessSupport.requireCourse(courseId);
        accessSupport.assertTeacherOwnsOrAdmin(course, actor);
        return accessSupport.toDetailDto(course, null);
    }

    @Transactional
    public CourseDetailDto createCourse(CourseUpsertRequest req, AuthenticatedUserPrincipal actor) {
        CategoryEntity category = categoryRepository.findById(req.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + req.categoryId()));

        String instructor = req.instructorName() != null && !req.instructorName().isBlank()
                ? req.instructorName().trim() : actor.fullName();

        CourseEntity course = CourseEntity.builder()
                .title(req.title().trim())
                .slug(accessSupport.ensureUniqueSlug(req.title(), req.slug(), null))
                .shortDescription(req.shortDescription())
                .description(req.description())
                .category(category)
                .thumbnail(req.thumbnail())
                .bannerImage(req.bannerImage())
                .youtubeVideoUrl(req.youtubeVideoUrl())
                .previewVideoUrl(req.youtubeVideoUrl())
                .primaryKeyword(req.primaryKeyword())
                .level(req.level() != null && !req.level().isBlank() ? req.level() : "Beginner")
                .language(req.language() != null && !req.language().isBlank() ? req.language() : "English")
                .duration(req.duration() != null && !req.duration().isBlank() ? req.duration() : "Self-paced")
                .author(instructor)
                .instructorName(instructor)
                .creatorId(actor.id())
                .creatorEmail(actor.email())
                .learningOutcomes(req.learningOutcomes())
                .prerequisites(req.prerequisites())
                .targetAudience(req.targetAudience())
                .visibility(req.visibility() != null ? req.visibility() : CourseVisibility.PUBLIC)
                .enrollmentMode(req.enrollmentMode() != null ? req.enrollmentMode() : EnrollmentMode.OPEN)
                .startDate(req.startDate())
                .endDate(req.endDate())
                .enrollmentLimit(req.enrollmentLimit())
                .certificateEnabled(req.certificateEnabled() != null ? req.certificateEnabled() : true)
                .certificateTemplateId(req.certificateTemplateId())
                .completionCriteria(req.completionCriteria() != null ? req.completionCriteria() : CompletionCriteria.ALL_LESSONS)
                .minCompletionPercent(req.minCompletionPercent() != null ? req.minCompletionPercent() : 100)
                .courseStatus(CourseStatus.DRAFT)
                .isPublished(false)
                .isActive(true)
                .versionNumber(1)
                .build();

        course = courseRepository.save(course);
        accessSupport.recordVersionSnapshot(course, actor, "Created course draft");
        auditLogService.log(actor, "CREATE_COURSE", "Course", String.valueOf(course.getId()), course.getTitle());
        invalidateCourseCaches(course.getId(), category.getId());
        return accessSupport.toDetailDto(course, null);
    }

    @Transactional
    public CourseDetailDto updateCourse(Long courseId, CourseUpsertRequest req, AuthenticatedUserPrincipal actor) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        accessSupport.assertTeacherOwnsOrAdmin(course, actor);

        CategoryEntity category = categoryRepository.findById(req.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + req.categoryId()));

        boolean wasPublished = course.getCourseStatus() == CourseStatus.PUBLISHED;
        course.setTitle(req.title().trim());
        course.setSlug(accessSupport.ensureUniqueSlug(req.title(), req.slug(), courseId));
        course.setShortDescription(req.shortDescription());
        course.setDescription(req.description());
        course.setCategory(category);
        if (req.thumbnail() != null) course.setThumbnail(req.thumbnail());
        if (req.bannerImage() != null) course.setBannerImage(req.bannerImage());
        if (req.youtubeVideoUrl() != null) {
            course.setYoutubeVideoUrl(req.youtubeVideoUrl());
            course.setPreviewVideoUrl(req.youtubeVideoUrl());
        }
        if (req.primaryKeyword() != null) course.setPrimaryKeyword(req.primaryKeyword());
        if (req.level() != null) course.setLevel(req.level());
        if (req.language() != null) course.setLanguage(req.language());
        if (req.duration() != null) course.setDuration(req.duration());
        if (req.instructorName() != null && !req.instructorName().isBlank()) {
            course.setInstructorName(req.instructorName().trim());
            course.setAuthor(req.instructorName().trim());
        }
        course.setLearningOutcomes(req.learningOutcomes());
        course.setPrerequisites(req.prerequisites());
        course.setTargetAudience(req.targetAudience());
        if (req.visibility() != null) course.setVisibility(req.visibility());
        if (req.enrollmentMode() != null) course.setEnrollmentMode(req.enrollmentMode());
        course.setStartDate(req.startDate());
        course.setEndDate(req.endDate());
        course.setEnrollmentLimit(req.enrollmentLimit());
        if (req.certificateEnabled() != null) course.setCertificateEnabled(req.certificateEnabled());
        course.setCertificateTemplateId(req.certificateTemplateId());
        if (req.completionCriteria() != null) course.setCompletionCriteria(req.completionCriteria());
        if (req.minCompletionPercent() != null) course.setMinCompletionPercent(req.minCompletionPercent());

        if (wasPublished) {
            course.setVersionNumber((course.getVersionNumber() != null ? course.getVersionNumber() : 1) + 1);
            accessSupport.recordVersionSnapshot(course, actor,
                    req.changeSummary() != null ? req.changeSummary() : "Edited published course");
        }

        course = courseRepository.save(course);
        auditLogService.log(actor, "UPDATE_COURSE", "Course", String.valueOf(courseId), course.getTitle());
        invalidateCourseCaches(courseId, category.getId());
        return accessSupport.toDetailDto(course, null);
    }

    @Transactional
    public CourseDetailDto updateSettings(Long courseId, CourseSettingsRequest req, AuthenticatedUserPrincipal actor) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        accessSupport.assertTeacherOwnsOrAdmin(course, actor);

        if (req.visibility() != null) course.setVisibility(req.visibility());
        if (req.enrollmentMode() != null) course.setEnrollmentMode(req.enrollmentMode());
        course.setStartDate(req.startDate());
        course.setEndDate(req.endDate());
        course.setEnrollmentLimit(req.enrollmentLimit());
        if (req.certificateEnabled() != null) course.setCertificateEnabled(req.certificateEnabled());
        course.setCertificateTemplateId(req.certificateTemplateId());
        if (req.completionCriteria() != null) course.setCompletionCriteria(req.completionCriteria());
        if (req.minCompletionPercent() != null) course.setMinCompletionPercent(req.minCompletionPercent());

        if (course.getCourseStatus() == CourseStatus.PUBLISHED) {
            course.setVersionNumber((course.getVersionNumber() != null ? course.getVersionNumber() : 1) + 1);
            accessSupport.recordVersionSnapshot(course, actor,
                    req.changeSummary() != null ? req.changeSummary() : "Updated course settings");
        }
        course = courseRepository.save(course);
        invalidateCourseCaches(courseId, course.getCategory().getId());
        return accessSupport.toDetailDto(course, null);
    }

    // ── Modules CRUD & Reorder ────────────────────────────────────────────────

    @Transactional
    public ModuleDetailDto addModule(Long courseId, ModuleSaveRequest req, AuthenticatedUserPrincipal actor) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        accessSupport.assertTeacherOwnsOrAdmin(course, actor);

        List<ModuleEntity> existing = moduleRepository.findByCourseIdOrderByModuleOrderAscIdAsc(courseId);
        int order = req.moduleOrder() != null ? req.moduleOrder() : (existing.size() + 1);

        ModuleEntity module = ModuleEntity.builder()
                .title(req.title().trim())
                .description(req.description())
                .moduleOrder(order)
                .isActive(req.isActive() != null ? req.isActive() : true)
                .course(course)
                .build();
        module = moduleRepository.save(module);
        bumpPublishedVersionIfNeeded(course, actor, "Added module: " + module.getTitle());
        invalidateCourseCaches(courseId, course.getCategory().getId());
        return new ModuleDetailDto(module.getId(), module.getTitle(), module.getDescription(),
                module.getModuleOrder(), module.getIsActive(), false, 0, 0, List.of());
    }

    @Transactional
    public ModuleDetailDto updateModule(Long courseId, Long moduleId, ModuleSaveRequest req, AuthenticatedUserPrincipal actor) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        accessSupport.assertTeacherOwnsOrAdmin(course, actor);

        ModuleEntity module = moduleRepository.findById(moduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Module not found: " + moduleId));
        if (!module.getCourse().getId().equals(courseId)) {
            throw new IllegalArgumentException("Module does not belong to this course.");
        }

        module.setTitle(req.title().trim());
        module.setDescription(req.description());
        if (req.moduleOrder() != null) module.setModuleOrder(req.moduleOrder());
        if (req.isActive() != null) module.setIsActive(req.isActive());
        moduleRepository.save(module);

        bumpPublishedVersionIfNeeded(course, actor, "Updated module: " + module.getTitle());
        invalidateCourseCaches(courseId, course.getCategory().getId());
        return accessSupport.buildModuleTree(courseId, null).stream()
                .filter(m -> m.id().equals(moduleId)).findFirst()
                .orElseThrow();
    }

    @Transactional
    public void deleteModule(Long courseId, Long moduleId, AuthenticatedUserPrincipal actor) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        accessSupport.assertTeacherOwnsOrAdmin(course, actor);

        ModuleEntity module = moduleRepository.findById(moduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Module not found: " + moduleId));
        if (!module.getCourse().getId().equals(courseId)) {
            throw new IllegalArgumentException("Module does not belong to this course.");
        }

        lessonRepository.deleteByModuleId(moduleId);
        moduleRepository.delete(module);
        bumpPublishedVersionIfNeeded(course, actor, "Deleted module: " + module.getTitle());
        invalidateCourseCaches(courseId, course.getCategory().getId());
    }

    @Transactional
    public List<ModuleDetailDto> reorderModules(Long courseId, ReorderIdsRequest req, AuthenticatedUserPrincipal actor) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        accessSupport.assertTeacherOwnsOrAdmin(course, actor);

        List<ModuleEntity> modules = moduleRepository.findByCourseIdOrderByModuleOrderAscIdAsc(courseId);
        Map<Long, ModuleEntity> map = new HashMap<>();
        modules.forEach(m -> map.put(m.getId(), m));

        int idx = 1;
        for (Long id : req.orderedIds()) {
            ModuleEntity m = map.get(id);
            if (m != null) {
                m.setModuleOrder(idx++);
                moduleRepository.save(m);
            }
        }
        invalidateCourseCaches(courseId, course.getCategory().getId());
        return accessSupport.buildModuleTree(courseId, null);
    }

    // ── Lessons & Resources CRUD & Reorder ────────────────────────────────────

    @Transactional
    public LessonDto addLesson(Long courseId, Long moduleId, LessonSaveRequest req, AuthenticatedUserPrincipal actor) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        accessSupport.assertTeacherOwnsOrAdmin(course, actor);

        ModuleEntity module = moduleRepository.findById(moduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Module not found: " + moduleId));
        if (!module.getCourse().getId().equals(courseId)) {
            throw new IllegalArgumentException("Module does not belong to this course.");
        }

        List<CourseLessonEntity> existing = lessonRepository.findByModuleIdOrderByLessonOrderAscIdAsc(moduleId);
        int order = req.lessonOrder() != null ? req.lessonOrder() : (existing.size() + 1);

        CourseLessonEntity lesson = CourseLessonEntity.builder()
                .courseId(courseId)
                .module(module)
                .title(req.title().trim())
                .description(req.description())
                .lessonType(req.lessonType())
                .lessonOrder(order)
                .durationMinutes(req.durationMinutes())
                .contentUrl(req.contentUrl())
                .storageKey(req.storageKey())
                .fileName(req.fileName())
                .fileSize(req.fileSize())
                .mimeType(req.mimeType())
                .textContent(req.textContent())
                .externalUrl(req.externalUrl())
                .isPreview(req.isPreview() != null ? req.isPreview() : false)
                .isMandatory(req.isMandatory() != null ? req.isMandatory() : true)
                .isActive(true)
                .build();
        lesson = lessonRepository.save(lesson);

        syncResources(lesson, req.resources());
        bumpPublishedVersionIfNeeded(course, actor, "Added lesson: " + lesson.getTitle());
        invalidateCourseCaches(courseId, course.getCategory().getId());
        return findLessonDto(courseId, lesson.getId());
    }

    @Transactional
    public LessonDto updateLesson(Long courseId, Long lessonId, LessonSaveRequest req, AuthenticatedUserPrincipal actor) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        accessSupport.assertTeacherOwnsOrAdmin(course, actor);

        CourseLessonEntity lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Lesson not found: " + lessonId));
        if (!lesson.getCourseId().equals(courseId)) {
            throw new IllegalArgumentException("Lesson does not belong to this course.");
        }

        lesson.setTitle(req.title().trim());
        lesson.setDescription(req.description());
        lesson.setLessonType(req.lessonType());
        if (req.lessonOrder() != null) lesson.setLessonOrder(req.lessonOrder());
        lesson.setDurationMinutes(req.durationMinutes());
        lesson.setContentUrl(req.contentUrl());
        lesson.setStorageKey(req.storageKey());
        lesson.setFileName(req.fileName());
        lesson.setFileSize(req.fileSize());
        lesson.setMimeType(req.mimeType());
        lesson.setTextContent(req.textContent());
        lesson.setExternalUrl(req.externalUrl());
        if (req.isPreview() != null) lesson.setIsPreview(req.isPreview());
        if (req.isMandatory() != null) lesson.setIsMandatory(req.isMandatory());
        lesson = lessonRepository.save(lesson);

        if (req.resources() != null) {
            syncResources(lesson, req.resources());
        }
        bumpPublishedVersionIfNeeded(course, actor, "Updated lesson: " + lesson.getTitle());
        invalidateCourseCaches(courseId, course.getCategory().getId());
        return findLessonDto(courseId, lessonId);
    }

    @Transactional
    public void deleteLesson(Long courseId, Long lessonId, AuthenticatedUserPrincipal actor) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        accessSupport.assertTeacherOwnsOrAdmin(course, actor);

        CourseLessonEntity lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Lesson not found: " + lessonId));
        if (!lesson.getCourseId().equals(courseId)) {
            throw new IllegalArgumentException("Lesson does not belong to this course.");
        }

        lessonRepository.delete(lesson);
        bumpPublishedVersionIfNeeded(course, actor, "Deleted lesson: " + lesson.getTitle());
        invalidateCourseCaches(courseId, course.getCategory().getId());
    }

    @Transactional
    public List<ModuleDetailDto> reorderLessons(Long courseId, Long moduleId, ReorderIdsRequest req, AuthenticatedUserPrincipal actor) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        accessSupport.assertTeacherOwnsOrAdmin(course, actor);

        List<CourseLessonEntity> lessons = lessonRepository.findByModuleIdOrderByLessonOrderAscIdAsc(moduleId);
        Map<Long, CourseLessonEntity> map = new HashMap<>();
        lessons.forEach(l -> map.put(l.getId(), l));

        int idx = 1;
        for (Long id : req.orderedIds()) {
            CourseLessonEntity l = map.get(id);
            if (l != null) {
                l.setLessonOrder(idx++);
                lessonRepository.save(l);
            }
        }
        invalidateCourseCaches(courseId, course.getCategory().getId());
        return accessSupport.buildModuleTree(courseId, null);
    }

    // ── Step 4: Quizzes & Assignments Integration ─────────────────────────────

    @Transactional
    public CourseAssessmentDto attachAssessment(Long courseId, AttachAssessmentRequest req, AuthenticatedUserPrincipal actor) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        accessSupport.assertTeacherOwnsOrAdmin(course, actor);

        QuizEntity quiz = quizRepository.findById(req.quizId())
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found: " + req.quizId()));

        if (quiz.getCourseId() == null) {
            quiz.setCourseId(courseId);
            quiz.setCourse(course.getTitle());
            quizRepository.save(quiz);
        }

        CourseAssessmentLinkEntity link = assessmentLinkRepository.findByCourseIdAndQuizId(courseId, quiz.getId())
                .orElseGet(() -> CourseAssessmentLinkEntity.builder()
                        .courseId(courseId)
                        .quizId(quiz.getId())
                        .build());

        link.setModuleId(req.moduleId());
        link.setAssessmentRole(req.assessmentRole() != null ? req.assessmentRole() : CourseAssessmentRole.QUIZ);
        link.setTitleOverride(req.titleOverride());
        link.setRequiredForCompletion(req.requiredForCompletion() != null ? req.requiredForCompletion() : true);
        link.setPassingPercent(req.passingPercent() != null ? req.passingPercent() : quiz.getPassingPercent());
        link.setMaxMarks(req.maxMarks() != null ? req.maxMarks() : quiz.getTotalMarks());
        link.setDueDate(req.dueDate() != null ? req.dueDate() : quiz.getDueDateTs());
        link.setOrderIndex(req.orderIndex() != null
                ? req.orderIndex()
                : assessmentLinkRepository.findByCourseIdOrderByOrderIndexAscIdAsc(courseId).size() + 1);
        assessmentLinkRepository.save(link);

        syncQuizAssignmentForEnrolledStudents(course, quiz, link.getDueDate(), actor);

        return accessSupport.buildCourseAssessments(courseId, null).stream()
                .filter(a -> a.quizId().equals(quiz.getId()))
                .findFirst()
                .orElseThrow();
    }

    @Transactional
    public CourseAssessmentDto createAndAttachAssessment(Long courseId, CreateInlineAssessmentRequest req, AuthenticatedUserPrincipal actor) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        accessSupport.assertTeacherOwnsOrAdmin(course, actor);

        int totalMarks = req.totalMarks() != null && req.totalMarks() > 0 ? req.totalMarks() : 100;
        int passingPct = req.passingPercent() != null ? req.passingPercent() : 60;

        QuizEntity quiz = QuizEntity.builder()
                .title(req.title().trim())
                .description(req.description())
                .instructions(req.instructions())
                .courseId(courseId)
                .course(course.getTitle())
                .teacherId(actor.id())
                .teacherName(actor.fullName())
                .durationMinutes(req.durationMinutes() != null ? req.durationMinutes() : 30)
                .totalMarks(totalMarks)
                .passingPercent(passingPct)
                .passingMarks((int) Math.ceil(totalMarks * (passingPct / 100.0)))
                .maxAttempts(req.maxAttempts() != null ? req.maxAttempts() : 2)
                .dueDateTs(req.dueDate())
                .status(QuizStatus.PUBLISHED)
                .certificateEnabled(req.certificateEnabled() != null ? req.certificateEnabled() : false)
                .build();
        quiz = quizRepository.save(quiz);

        return attachAssessment(courseId, new AttachAssessmentRequest(
                quiz.getId(),
                req.moduleId(),
                req.assessmentRole() != null ? req.assessmentRole() : CourseAssessmentRole.QUIZ,
                null,
                req.requiredForCompletion() != null ? req.requiredForCompletion() : true,
                passingPct,
                totalMarks,
                req.dueDate(),
                null
        ), actor);
    }

    @Transactional
    public void detachAssessment(Long courseId, Long quizId, AuthenticatedUserPrincipal actor) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        accessSupport.assertTeacherOwnsOrAdmin(course, actor);
        assessmentLinkRepository.deleteByCourseIdAndQuizId(courseId, quizId);
    }

    // ── Step 6: Publish / Draft / Schedule / Archive ──────────────────────────

    @Transactional
    public CourseDetailDto publishOrScheduleCourse(Long courseId, CoursePublishRequest req, AuthenticatedUserPrincipal actor) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        accessSupport.assertTeacherOwnsOrAdmin(course, actor);

        if (req != null && Boolean.TRUE.equals(req.saveAsDraft())) {
            course.setCourseStatus(CourseStatus.DRAFT);
            course.setIsPublished(false);
            course.setScheduledPublishAt(null);
            course = courseRepository.save(course);
            accessSupport.recordVersionSnapshot(course, actor,
                    req.changeSummary() != null ? req.changeSummary() : "Saved as draft");
            invalidateCourseCaches(courseId, course.getCategory().getId());
            return accessSupport.toDetailDto(course, null);
        }

        if (req != null && req.scheduledPublishAt() != null && req.scheduledPublishAt().isAfter(LocalDateTime.now())) {
            course.setCourseStatus(CourseStatus.SCHEDULED);
            course.setScheduledPublishAt(req.scheduledPublishAt());
            course.setIsPublished(false);
            course = courseRepository.save(course);
            accessSupport.recordVersionSnapshot(course, actor,
                    "Scheduled publication for " + req.scheduledPublishAt());
            auditLogService.log(actor, "SCHEDULE_COURSE", "Course", String.valueOf(courseId), course.getTitle());
            invalidateCourseCaches(courseId, course.getCategory().getId());
            return accessSupport.toDetailDto(course, null);
        }

        AssessmentPolicyEntity policy = policyService.getPolicy();
        boolean needsApproval = actor.role() != Role.ADMIN && Boolean.TRUE.equals(policy.getRequireAdminApprovalForCourse());

        if (needsApproval) {
            course.setCourseStatus(CourseStatus.PENDING_APPROVAL);
            course.setIsPublished(false);
            course.setRejectionReason(null);
            course = courseRepository.save(course);
            accessSupport.recordVersionSnapshot(course, actor, "Submitted course for admin approval");
            auditLogService.log(actor, "SUBMIT_COURSE_APPROVAL", "Course", String.valueOf(courseId), course.getTitle());
        } else {
            course.setCourseStatus(CourseStatus.PUBLISHED);
            course.setIsPublished(true);
            course.setIsActive(true);
            course.setPublishedAt(LocalDateTime.now());
            course.setScheduledPublishAt(null);
            course.setRejectionReason(null);
            course = courseRepository.save(course);
            accessSupport.recordVersionSnapshot(course, actor,
                    req != null && req.changeSummary() != null ? req.changeSummary() : "Published course");
            auditLogService.log(actor, "PUBLISH_COURSE", "Course", String.valueOf(courseId), course.getTitle());
        }

        invalidateCourseCaches(courseId, course.getCategory().getId());
        return accessSupport.toDetailDto(course, null);
    }

    @Transactional
    public CourseDetailDto archiveCourse(Long courseId, AuthenticatedUserPrincipal actor) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        accessSupport.assertTeacherOwnsOrAdmin(course, actor);

        course.setCourseStatus(CourseStatus.ARCHIVED);
        course.setIsPublished(false);
        course.setArchivedAt(LocalDateTime.now());
        course = courseRepository.save(course);
        accessSupport.recordVersionSnapshot(course, actor, "Archived course");
        auditLogService.log(actor, "ARCHIVE_COURSE", "Course", String.valueOf(courseId), course.getTitle());
        invalidateCourseCaches(courseId, course.getCategory().getId());
        return accessSupport.toDetailDto(course, null);
    }

    @Transactional
    public void deleteCourse(Long courseId, AuthenticatedUserPrincipal actor) {
        CourseEntity course = accessSupport.requireCourse(courseId);
        accessSupport.assertTeacherOwnsOrAdmin(course, actor);
        long enrolled = enrollmentRepository.countByCourseIdAndEnrollmentStatusIn(
                courseId, List.of(EnrollmentStatus.ENROLLED, EnrollmentStatus.COMPLETED));
        if (enrolled > 0 && actor.role() != Role.ADMIN) {
            throw new IllegalStateException("Cannot delete a course with enrolled students. Archive it instead.");
        }
        Long categoryId = course.getCategory() != null ? course.getCategory().getId() : null;
        courseRepository.delete(course);
        auditLogService.log(actor, "DELETE_COURSE", "Course", String.valueOf(courseId), course.getTitle());
        invalidateCourseCaches(courseId, categoryId);
    }

    @Transactional
    public void activateScheduledCourses() {
        List<CourseEntity> due = courseRepository.findByCourseStatusAndScheduledPublishAtBefore(
                CourseStatus.SCHEDULED, LocalDateTime.now());
        for (CourseEntity course : due) {
            course.setCourseStatus(CourseStatus.PUBLISHED);
            course.setIsPublished(true);
            course.setIsActive(true);
            course.setPublishedAt(LocalDateTime.now());
            courseRepository.save(course);
        }
    }

    private void syncResources(CourseLessonEntity lesson, List<LessonResourceRequest> resources) {
        if (resources == null) return;
        lesson.getResources().clear();
        int idx = 1;
        for (LessonResourceRequest rr : resources) {
            lesson.getResources().add(LessonResourceEntity.builder()
                    .lesson(lesson)
                    .courseId(lesson.getCourseId())
                    .title(rr.title())
                    .resourceType(rr.resourceType() != null ? rr.resourceType() : LessonType.PDF)
                    .fileUrl(rr.fileUrl())
                    .fileName(rr.fileName())
                    .fileSize(rr.fileSize())
                    .mimeType(rr.mimeType())
                    .orderIndex(rr.orderIndex() != null ? rr.orderIndex() : idx++)
                    .build());
        }
        lessonRepository.save(lesson);
    }

    private LessonDto findLessonDto(Long courseId, Long lessonId) {
        return accessSupport.buildModuleTree(courseId, null).stream()
                .flatMap(m -> m.lessons().stream())
                .filter(l -> l.id().equals(lessonId))
                .findFirst()
                .orElseThrow();
    }

    private void bumpPublishedVersionIfNeeded(CourseEntity course, AuthenticatedUserPrincipal actor, String summary) {
        if (course.getCourseStatus() == CourseStatus.PUBLISHED) {
            course.setVersionNumber((course.getVersionNumber() != null ? course.getVersionNumber() : 1) + 1);
            courseRepository.save(course);
            accessSupport.recordVersionSnapshot(course, actor, summary);
        }
    }

    private void syncQuizAssignmentForEnrolledStudents(
            CourseEntity course, QuizEntity quiz, LocalDateTime dueDate, AuthenticatedUserPrincipal actor) {
        List<Long> studentIds = enrollmentRepository
                .findByCourseIdAndEnrollmentStatusIn(course.getId(), List.of(EnrollmentStatus.ENROLLED, EnrollmentStatus.COMPLETED))
                .stream().map(CourseEnrollmentEntity::getStudentId).toList();
        if (studentIds.isEmpty()) return;

        try {
            quizAssignmentService.assignQuiz(
                    quiz.getId(),
                    new AssignQuizRequest(AssignmentTargetType.STUDENTS, course.getId(), studentIds, null, dueDate, "Assigned via course: " + course.getTitle()),
                    actor
            );
        } catch (Exception ignored) {
            // Avoid failing course save if quiz assignment already exists
        }
    }

    private void invalidateCourseCaches(Long courseId, Long categoryId) {
        redisService.delete("courses_all");
        if (courseId != null) redisService.delete("course_" + courseId);
        if (categoryId != null) redisService.delete("category_courses_" + categoryId);
    }
}
