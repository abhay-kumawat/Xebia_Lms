package com.abhay.lms.service;

import com.abhay.lms.dto.course.CoursePlatformDtos.*;
import com.abhay.lms.entity.auth.Role;
import com.abhay.lms.entity.learning.*;
import com.abhay.lms.repository.*;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class CourseAnalyticsService {

    private final CourseRepository courseRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final CourseProgressRepository courseProgressRepository;
    private final CourseAssessmentLinkRepository assessmentLinkRepository;
    private final QuizResultRepository quizResultRepository;
    private final IssuedCertificateRepository certificateRepository;

    public CourseAnalyticsService(
            CourseRepository courseRepository,
            CourseEnrollmentRepository enrollmentRepository,
            CourseProgressRepository courseProgressRepository,
            CourseAssessmentLinkRepository assessmentLinkRepository,
            QuizResultRepository quizResultRepository,
            IssuedCertificateRepository certificateRepository
    ) {
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.courseProgressRepository = courseProgressRepository;
        this.assessmentLinkRepository = assessmentLinkRepository;
        this.quizResultRepository = quizResultRepository;
        this.certificateRepository = certificateRepository;
    }

    public TeacherCourseAnalyticsSummary getCourseAnalytics(AuthenticatedUserPrincipal actor, boolean platformWide) {
        List<CourseEntity> courses = (platformWide || actor.role() == Role.ADMIN)
                ? courseRepository.findAllWithCategory()
                : courseRepository.findByCreatorIdOrderByUpdatedAtDesc(actor.id());

        long totalCourses = courses.size();
        long published = courses.stream().filter(c -> c.getCourseStatus() == CourseStatus.PUBLISHED).count();
        long draft = courses.stream().filter(c -> c.getCourseStatus() == CourseStatus.DRAFT).count();
        long archived = courses.stream().filter(c -> c.getCourseStatus() == CourseStatus.ARCHIVED).count();
        long pendingApproval = courses.stream().filter(c -> c.getCourseStatus() == CourseStatus.PENDING_APPROVAL).count();

        List<CourseAnalyticsItem> items = new ArrayList<>();
        Set<Long> distinctEnrolledStudents = new HashSet<>();
        long totalEnrollments = 0;
        long totalCompletions = 0;
        List<Double> progressSamples = new ArrayList<>();
        List<Double> quizScoreSamples = new ArrayList<>();

        for (CourseEntity c : courses) {
            List<CourseEnrollmentEntity> enrolled = enrollmentRepository.findByCourseIdAndEnrollmentStatusIn(
                    c.getId(), List.of(EnrollmentStatus.ENROLLED, EnrollmentStatus.COMPLETED));
            enrolled.forEach(e -> distinctEnrolledStudents.add(e.getStudentId()));
            long enrolledCount = enrolled.size();
            totalEnrollments += enrolledCount;

            List<CourseProgressEntity> progressRows = courseProgressRepository.findByCourseId(c.getId());
            long completedStudents = progressRows.stream().filter(p -> Boolean.TRUE.equals(p.getCompleted())).count();
            totalCompletions += completedStudents;

            double avgProgress = progressRows.isEmpty() ? 0.0 :
                    progressRows.stream().mapToDouble(p -> p.getProgressPercent() != null ? p.getProgressPercent() : 0.0).average().orElse(0.0);
            progressRows.forEach(p -> progressSamples.add(p.getProgressPercent() != null ? p.getProgressPercent() : 0.0));

            double completionRate = enrolledCount > 0 ? Math.round((completedStudents * 1000.0) / enrolledCount) / 10.0 : 0.0;

            List<Long> quizIds = assessmentLinkRepository.findByCourseIdOrderByOrderIndexAscIdAsc(c.getId())
                    .stream().map(CourseAssessmentLinkEntity::getQuizId).toList();
            double avgQuizScore = 0.0;
            if (!quizIds.isEmpty()) {
                List<QuizResultEntity> results = quizResultRepository.findByQuizIdIn(quizIds).stream()
                        .filter(r -> r.getResultStatus() == ResultStatus.PUBLISHED)
                        .toList();
                if (!results.isEmpty()) {
                    avgQuizScore = results.stream().mapToDouble(QuizResultEntity::getPercentage).average().orElse(0.0);
                    results.forEach(r -> quizScoreSamples.add(r.getPercentage()));
                }
            }

            long certsIssued = certificateRepository.findByCourseId(c.getId()).stream()
                    .filter(cert -> cert.getStatus() == CertificateStatus.VALID)
                    .count();

            items.add(new CourseAnalyticsItem(
                    c.getId(),
                    c.getTitle(),
                    c.getCategory() != null ? c.getCategory().getName() : "General",
                    c.getCourseStatus(),
                    enrolledCount,
                    completedStudents,
                    completionRate,
                    Math.round(avgProgress * 10.0) / 10.0,
                    Math.round(avgQuizScore * 10.0) / 10.0,
                    certsIssued
            ));
        }

        double overallCompletion = totalEnrollments > 0
                ? Math.round((totalCompletions * 1000.0) / totalEnrollments) / 10.0 : 0.0;
        double avgStudentProgress = progressSamples.isEmpty() ? 0.0
                : Math.round(progressSamples.stream().mapToDouble(Double::doubleValue).average().orElse(0.0) * 10.0) / 10.0;
        double avgAssessmentPerf = quizScoreSamples.isEmpty() ? 0.0
                : Math.round(quizScoreSamples.stream().mapToDouble(Double::doubleValue).average().orElse(0.0) * 10.0) / 10.0;

        return new TeacherCourseAnalyticsSummary(
                totalCourses,
                published,
                draft,
                archived,
                pendingApproval,
                distinctEnrolledStudents.size(),
                overallCompletion,
                avgStudentProgress,
                avgAssessmentPerf,
                items
        );
    }
}
