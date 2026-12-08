package com.abhay.lms.service;

import com.abhay.lms.dto.course.CoursePlatformDtos.*;
import com.abhay.lms.entity.auth.Role;
import com.abhay.lms.entity.learning.*;
import com.abhay.lms.exception.ResourceNotFoundException;
import com.abhay.lms.repository.*;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

@Component
public class CourseAccessSupport {

    private final CourseRepository courseRepository;
    private final ModuleRepository moduleRepository;
    private final CourseLessonRepository lessonRepository;
    private final LessonResourceRepository resourceRepository;
    private final CourseAssessmentLinkRepository assessmentLinkRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final CourseProgressRepository courseProgressRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final CourseVersionHistoryRepository versionHistoryRepository;
    private final QuizRepository quizRepository;
    private final QuizResultRepository quizResultRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final ObjectMapper objectMapper;

    public CourseAccessSupport(
            CourseRepository courseRepository,
            ModuleRepository moduleRepository,
            CourseLessonRepository lessonRepository,
            LessonResourceRepository resourceRepository,
            CourseAssessmentLinkRepository assessmentLinkRepository,
            CourseEnrollmentRepository enrollmentRepository,
            CourseProgressRepository courseProgressRepository,
            LessonProgressRepository lessonProgressRepository,
            CourseVersionHistoryRepository versionHistoryRepository,
            QuizRepository quizRepository,
            QuizResultRepository quizResultRepository,
            QuizAttemptRepository quizAttemptRepository,
            ObjectMapper objectMapper
    ) {
        this.courseRepository = courseRepository;
        this.moduleRepository = moduleRepository;
        this.lessonRepository = lessonRepository;
        this.resourceRepository = resourceRepository;
        this.assessmentLinkRepository = assessmentLinkRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.courseProgressRepository = courseProgressRepository;
        this.lessonProgressRepository = lessonProgressRepository;
        this.versionHistoryRepository = versionHistoryRepository;
        this.quizRepository = quizRepository;
        this.quizResultRepository = quizResultRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.objectMapper = objectMapper;
    }

    public CourseEntity requireCourse(Long courseId) {
        return courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found: " + courseId));
    }

    public void assertTeacherOwnsOrAdmin(CourseEntity course, AuthenticatedUserPrincipal actor) {
        if (actor.role() == Role.ADMIN) return;
        if (actor.role() != Role.TEACHER) {
            throw new AccessDeniedException("Only teachers or administrators can manage courses.");
        }
        if (course.getCreatorId() != null && !course.getCreatorId().equals(actor.id())) {
            throw new AccessDeniedException("You can only manage courses you created.");
        }
    }

    public String ensureUniqueSlug(String rawTitle, String requestedSlug, Long excludeCourseId) {
        String base = (requestedSlug != null && !requestedSlug.isBlank() ? requestedSlug : rawTitle)
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (base.isEmpty()) base = "course";
        if (base.length() > 210) base = base.substring(0, 210);

        String candidate = base;
        int counter = 1;
        while (true) {
            Optional<CourseEntity> existing = courseRepository.findBySlug(candidate);
            if (existing.isEmpty() || (excludeCourseId != null && existing.get().getId().equals(excludeCourseId))) {
                return candidate;
            }
            candidate = base + "-" + (++counter);
        }
    }

    public void recordVersionSnapshot(CourseEntity course, AuthenticatedUserPrincipal actor, String summary) {
        List<ModuleEntity> modules = moduleRepository.findByCourseIdOrderByModuleOrderAscIdAsc(course.getId());
        List<CourseLessonEntity> lessons = lessonRepository.findByCourseIdOrderByLessonOrderAscIdAsc(course.getId());
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("title", course.getTitle());
        snapshot.put("status", course.getCourseStatus());
        snapshot.put("versionNumber", course.getVersionNumber());
        snapshot.put("moduleCount", modules.size());
        snapshot.put("lessonCount", lessons.size());
        snapshot.put("completionCriteria", course.getCompletionCriteria());
        snapshot.put("certificateEnabled", course.getCertificateEnabled());

        String json = "{}";
        try {
            json = objectMapper.writeValueAsString(snapshot);
        } catch (Exception ignored) {}

        versionHistoryRepository.save(CourseVersionHistoryEntity.builder()
                .courseId(course.getId())
                .versionNumber(course.getVersionNumber() != null ? course.getVersionNumber() : 1)
                .statusSnapshot(course.getCourseStatus())
                .editedById(actor != null ? actor.id() : null)
                .editedByName(actor != null ? actor.fullName() : "System")
                .changeSummary(summary != null && !summary.isBlank() ? summary : "Updated course")
                .snapshotJson(json)
                .build());
    }

    public CourseSummaryDto toSummaryDto(CourseEntity course, Long viewerStudentId) {
        List<ModuleEntity> modules = moduleRepository.findByCourseIdOrderByModuleOrderAscIdAsc(course.getId());
        List<CourseLessonEntity> lessons = lessonRepository.findByCourseIdOrderByLessonOrderAscIdAsc(course.getId());
        List<CourseAssessmentLinkEntity> assessments = assessmentLinkRepository.findByCourseIdOrderByOrderIndexAscIdAsc(course.getId());

        List<EnrollmentStatus> activeStatuses = List.of(EnrollmentStatus.ENROLLED, EnrollmentStatus.COMPLETED);
        long enrolledCount = enrollmentRepository.countByCourseIdAndEnrollmentStatusIn(course.getId(), activeStatuses);
        long pendingCount = enrollmentRepository.countByCourseIdAndEnrollmentStatus(course.getId(), EnrollmentStatus.PENDING);

        List<CourseProgressEntity> progressRows = courseProgressRepository.findByCourseId(course.getId());
        double avgProgress = progressRows.isEmpty() ? 0.0 :
                progressRows.stream().mapToDouble(p -> p.getProgressPercent() != null ? p.getProgressPercent() : 0.0).average().orElse(0.0);
        long completedCount = progressRows.stream().filter(p -> Boolean.TRUE.equals(p.getCompleted())).count();
        double completionRate = enrolledCount > 0 ? Math.round((completedCount * 1000.0) / enrolledCount) / 10.0 : 0.0;

        EnrollmentStatus myStatus = null;
        Double myProgress = null;
        Boolean myCompleted = null;
        String myCertId = null;

        if (viewerStudentId != null) {
            Optional<CourseEnrollmentEntity> enr = enrollmentRepository.findByCourseIdAndStudentId(course.getId(), viewerStudentId);
            if (enr.isPresent()) {
                myStatus = enr.get().getEnrollmentStatus();
            }
            Optional<CourseProgressEntity> prog = courseProgressRepository.findByCourseIdAndStudentId(course.getId(), viewerStudentId);
            if (prog.isPresent()) {
                myProgress = prog.get().getProgressPercent();
                myCompleted = prog.get().getCompleted();
                myCertId = prog.get().getCertificateId();
            }
        }

        String instructor = course.getInstructorName() != null && !course.getInstructorName().isBlank()
                ? course.getInstructorName()
                : (course.getAuthor() != null && !course.getAuthor().isBlank() ? course.getAuthor() : "Xebia Faculty");

        return new CourseSummaryDto(
                course.getId(),
                course.getTitle(),
                course.getSlug(),
                course.getShortDescription(),
                course.getDescription(),
                course.getCategory() != null ? course.getCategory().getId() : null,
                course.getCategory() != null ? course.getCategory().getName() : "General",
                course.getThumbnail(),
                course.getBannerImage(),
                course.getYoutubeVideoUrl(),
                course.getPrimaryKeyword(),
                (course.getYoutubeVideoUrl() != null && !course.getYoutubeVideoUrl().isBlank())
                        || lessons.stream().anyMatch(l -> l.getLessonType() == LessonType.YOUTUBE),
                course.getLevel(),
                course.getLanguage(),
                course.getDuration(),
                course.getCreatorId(),
                course.getCreatorEmail(),
                instructor,
                course.getCourseStatus(),
                course.getVisibility(),
                course.getEnrollmentMode(),
                course.getStartDate(),
                course.getEndDate(),
                course.getEnrollmentLimit(),
                course.getCertificateEnabled(),
                course.getCompletionCriteria(),
                course.getMinCompletionPercent(),
                course.getIsActive(),
                course.getIsPublished(),
                course.getVersionNumber(),
                modules.size(),
                lessons.size(),
                assessments.size(),
                enrolledCount,
                pendingCount,
                Math.round(avgProgress * 10.0) / 10.0,
                completionRate,
                myStatus,
                myProgress,
                myCompleted,
                myCertId,
                course.getScheduledPublishAt(),
                course.getPublishedAt(),
                course.getArchivedAt(),
                course.getRejectionReason(),
                course.getCreatedAt(),
                course.getUpdatedAt()
        );
    }

    public List<ModuleDetailDto> buildModuleTree(Long courseId, Long viewerStudentId) {
        List<ModuleEntity> modules = moduleRepository.findByCourseIdOrderByModuleOrderAscIdAsc(courseId);
        List<CourseLessonEntity> allLessons = lessonRepository.findByCourseIdOrderByLessonOrderAscIdAsc(courseId);
        List<LessonResourceEntity> allResources = resourceRepository.findByCourseIdOrderByOrderIndexAscIdAsc(courseId);

        Map<Long, List<LessonResourceEntity>> resourcesByLesson = allResources.stream()
                .collect(Collectors.groupingBy(r -> r.getLesson().getId()));
        Map<Long, List<CourseLessonEntity>> lessonsByModule = allLessons.stream()
                .collect(Collectors.groupingBy(l -> l.getModule().getId()));

        Map<Long, LessonProgressEntity> progressByLesson = new HashMap<>();
        if (viewerStudentId != null) {
            lessonProgressRepository.findByCourseIdAndStudentId(courseId, viewerStudentId)
                    .forEach(lp -> progressByLesson.put(lp.getLessonId(), lp));
        }

        List<ModuleDetailDto> result = new ArrayList<>();
        for (ModuleEntity module : modules) {
            List<CourseLessonEntity> moduleLessons = lessonsByModule.getOrDefault(module.getId(), List.of());
            List<LessonDto> lessonDtos = new ArrayList<>();
            int completedLessons = 0;

            for (CourseLessonEntity lesson : moduleLessons) {
                LessonProgressEntity lp = progressByLesson.get(lesson.getId());
                boolean isCompleted = lp != null && Boolean.TRUE.equals(lp.getCompleted());
                if (isCompleted) completedLessons++;

                List<LessonResourceDto> resDtos = resourcesByLesson.getOrDefault(lesson.getId(), List.of()).stream()
                        .map(r -> new LessonResourceDto(
                                r.getId(), r.getTitle(), r.getResourceType(),
                                r.getFileUrl(), r.getFileName(), r.getFileSize(),
                                r.getMimeType(), r.getOrderIndex()))
                        .toList();

                lessonDtos.add(new LessonDto(
                        lesson.getId(),
                        courseId,
                        module.getId(),
                        lesson.getTitle(),
                        lesson.getDescription(),
                        lesson.getLessonType(),
                        lesson.getLessonOrder(),
                        lesson.getDurationMinutes(),
                        lesson.getContentUrl(),
                        lesson.getStorageKey(),
                        lesson.getFileName(),
                        lesson.getFileSize(),
                        lesson.getMimeType(),
                        lesson.getTextContent(),
                        lesson.getExternalUrl(),
                        lesson.getIsPreview(),
                        lesson.getIsMandatory(),
                        isCompleted,
                        lp != null ? lp.getLastPositionSeconds() : 0,
                        resDtos
                ));
            }

            boolean moduleCompleted = !lessonDtos.isEmpty() && completedLessons == lessonDtos.size();
            result.add(new ModuleDetailDto(
                    module.getId(),
                    module.getTitle(),
                    module.getDescription(),
                    module.getModuleOrder(),
                    module.getIsActive(),
                    moduleCompleted,
                    completedLessons,
                    lessonDtos.size(),
                    lessonDtos
            ));
        }
        return result;
    }

    public List<CourseAssessmentDto> buildCourseAssessments(Long courseId, Long viewerStudentId) {
        List<CourseAssessmentLinkEntity> links = assessmentLinkRepository.findByCourseIdOrderByOrderIndexAscIdAsc(courseId);
        if (links.isEmpty()) return List.of();

        List<Long> quizIds = links.stream().map(CourseAssessmentLinkEntity::getQuizId).toList();
        Map<Long, QuizEntity> quizMap = quizRepository.findAllById(quizIds).stream()
                .collect(Collectors.toMap(QuizEntity::getId, q -> q));

        Map<Long, QuizResultEntity> publishedResultsByQuiz = new HashMap<>();
        Map<Long, AttemptStatus> latestAttemptStatusByQuiz = new HashMap<>();

        if (viewerStudentId != null) {
            quizResultRepository.findByStudentIdAndQuizIdIn(viewerStudentId, quizIds).stream()
                    .filter(r -> r.getResultStatus() == ResultStatus.PUBLISHED)
                    .forEach(r -> publishedResultsByQuiz.merge(r.getQuizId(), r,
                            (a, b) -> (a.getPercentage() >= b.getPercentage() ? a : b)));

            quizAttemptRepository.findByStudentIdOrderByStartedAtDesc(viewerStudentId).stream()
                    .filter(a -> quizIds.contains(a.getQuizId()))
                    .forEach(a -> latestAttemptStatusByQuiz.putIfAbsent(a.getQuizId(), a.getStatus()));
        }

        List<CourseAssessmentDto> out = new ArrayList<>();
        for (CourseAssessmentLinkEntity link : links) {
            QuizEntity quiz = quizMap.get(link.getQuizId());
            if (quiz == null) continue;
            QuizResultEntity res = publishedResultsByQuiz.get(quiz.getId());
            AttemptStatus attemptStatus = latestAttemptStatusByQuiz.get(quiz.getId());

            out.add(new CourseAssessmentDto(
                    link.getId(),
                    courseId,
                    link.getModuleId(),
                    quiz.getId(),
                    link.getTitleOverride() != null && !link.getTitleOverride().isBlank() ? link.getTitleOverride() : quiz.getTitle(),
                    quiz.getDescription(),
                    link.getAssessmentRole(),
                    quiz.getStatus(),
                    quiz.getDurationMinutes(),
                    link.getMaxMarks() != null ? link.getMaxMarks() : quiz.getTotalMarks(),
                    link.getPassingPercent() != null ? link.getPassingPercent() : quiz.getPassingPercent(),
                    quiz.getMaxAttempts(),
                    link.getRequiredForCompletion(),
                    link.getDueDate() != null ? link.getDueDate() : quiz.getDueDateTs(),
                    link.getOrderIndex(),
                    res != null ? res.getPassed() : null,
                    res != null ? res.getPercentage() : null,
                    attemptStatus != null ? attemptStatus.name() : null
            ));
        }
        return out;
    }

    public CourseDetailDto toDetailDto(CourseEntity course, Long viewerStudentId) {
        List<CourseVersionDto> versions = versionHistoryRepository
                .findByCourseIdOrderByVersionNumberDescCreatedAtDesc(course.getId()).stream()
                .map(v -> new CourseVersionDto(
                        v.getId(), v.getVersionNumber(), v.getStatusSnapshot(),
                        v.getEditedByName(), v.getChangeSummary(), v.getCreatedAt()))
                .toList();

        return new CourseDetailDto(
                toSummaryDto(course, viewerStudentId),
                course.getLearningOutcomes(),
                course.getPrerequisites(),
                course.getTargetAudience(),
                course.getCertificateTemplateId(),
                buildModuleTree(course.getId(), viewerStudentId),
                buildCourseAssessments(course.getId(), viewerStudentId),
                versions
        );
    }
}
