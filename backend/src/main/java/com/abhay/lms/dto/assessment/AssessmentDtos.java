package com.abhay.lms.dto.assessment;

import com.abhay.lms.entity.learning.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;

public class AssessmentDtos {

    public record QuestionOptionDto(
            Long id,
            String optionLabel,
            String optionText,
            Boolean isCorrect, // Null when sent to student during active attempt
            Integer orderIndex
    ) {}

    public record QuestionOptionInput(
            String optionText,
            Boolean isCorrect
    ) {}

    public record QuestionInput(
            QuestionType questionType,
            @NotBlank(message = "Question text is required") String question,
            String instructions,
            String attachmentUrl,
            Integer marks,
            String explanation,
            String correctAnswerText,
            List<QuestionOptionInput> options,
            // Legacy fields fallback for backward compatibility
            String optionA,
            String optionB,
            String optionC,
            String optionD,
            String correctAnswer
    ) {}

    public record QuizUpsertRequest(
            @NotBlank(message = "Quiz title is required") String title,
            String course,
            Long courseId,
            String description,
            String instructions,
            Integer durationMinutes,
            Integer passingPercent,
            Integer passingMarks,
            Integer maxAttempts,
            LocalDateTime startDate,
            LocalDateTime dueDateTs,
            String dueDate,
            QuizStatus status,
            Boolean certificateEnabled,
            Long certificateTemplateId,
            Boolean randomizeQuestions,
            Boolean randomizeOptions,
            Boolean showExplanations,
            Boolean allowReviewAfterPublish,
            List<QuestionInput> questions
    ) {}

    public record QuizQuestionResponse(
            Long id,
            QuestionType questionType,
            Integer orderIndex,
            String question,
            String instructions,
            String attachmentUrl,
            Integer marks,
            String explanation, // Null unless authorized after publish
            String correctAnswerText, // Null unless teacher/admin or published review
            List<QuestionOptionDto> options
    ) {}

    public record QuizSummaryResponse(
            Long id,
            String title,
            String course,
            Long courseId,
            Long teacherId,
            String teacherName,
            String description,
            String instructions,
            Integer durationMinutes,
            Integer passingPercent,
            Integer passingMarks,
            Integer totalMarks,
            Integer maxAttempts,
            LocalDateTime startDate,
            LocalDateTime dueDateTs,
            String dueDate,
            QuizStatus status,
            QuizStatus effectiveStatus,
            Boolean certificateEnabled,
            Long certificateTemplateId,
            Boolean randomizeQuestions,
            Boolean randomizeOptions,
            Boolean showExplanations,
            Boolean allowReviewAfterPublish,
            Integer questionsCount,
            Long assignedStudentsCount,
            Long submissionsCount,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {}

    public record QuizDetailResponse(
            QuizSummaryResponse summary,
            List<QuizQuestionResponse> questions
    ) {}

    public record AssignQuizRequest(
            @NotNull(message = "Assignment target type is required") AssignmentTargetType assignmentType,
            Long courseId,
            List<Long> studentIds,
            Long groupId,
            LocalDateTime dueDate,
            String notes
    ) {}

    public record StudentGroupCreateRequest(
            @NotBlank(message = "Group name is required") String name,
            String description,
            Long courseId,
            List<Long> studentIds
    ) {}

    public record SaveAnswerRequest(
            @NotNull Long questionId,
            List<Long> selectedOptionIds,
            String textAnswer,
            String fileUrl,
            String fileName,
            Boolean markedForReview
    ) {}

    public record SubmitAttemptRequest(
            List<SaveAnswerRequest> answers,
            Boolean autoSubmitted
    ) {}

    public record StudentAnswerView(
            Long answerId,
            Long questionId,
            QuestionType questionType,
            String questionText,
            String instructions,
            String attachmentUrl,
            Integer maxMarks,
            List<QuestionOptionDto> options,
            List<Long> selectedOptionIds,
            String textAnswer,
            String fileUrl,
            String fileName,
            Boolean markedForReview,
            Boolean isCorrect,
            Double autoMarksAwarded,
            Double manualMarksAwarded,
            Double finalMarks,
            String teacherComment,
            String explanation
    ) {}

    public record AttemptDetailResponse(
            Long attemptId,
            Long quizId,
            String quizTitle,
            String courseName,
            Long studentId,
            String studentName,
            String studentEmail,
            Integer attemptNumber,
            AttemptStatus status,
            LocalDateTime startedAt,
            LocalDateTime expiresAt,
            long remainingSeconds,
            LocalDateTime submittedAt,
            Boolean autoSubmitted,
            Boolean locked,
            Double autoGradedMarks,
            Double manualMarks,
            Double obtainedMarks,
            Double totalMarks,
            Double percentage,
            Integer passingMarks,
            Boolean passed,
            Integer correctCount,
            Integer incorrectCount,
            Integer unansweredCount,
            String overallFeedback,
            Boolean resultPublished,
            Boolean certificateEnabled,
            String certificateId,
            List<StudentAnswerView> answers
    ) {}

    public record StudentAssignedQuizCard(
            Long quizId,
            String title,
            String courseName,
            String teacherName,
            Integer totalMarks,
            Integer passingMarks,
            Integer passingPercent,
            Integer durationMinutes,
            LocalDateTime startDate,
            LocalDateTime dueDate,
            Integer maxAttempts,
            long attemptsUsed,
            long attemptsRemaining,
            QuizStatus quizStatus,
            String submissionStatus,
            Long activeAttemptId,
            Long latestAttemptId,
            AttemptStatus latestAttemptStatus,
            Boolean resultPublished,
            Double latestObtainedMarks,
            Double latestPercentage,
            Boolean passed,
            String certificateId
    ) {}

    public record QuestionGradeInput(
            @NotNull Long questionId,
            @NotNull Double marksAwarded,
            String comment
    ) {}

    public record EvaluateSubmissionRequest(
            List<QuestionGradeInput> questionGrades,
            String overallFeedback,
            Boolean saveAsDraft,
            Boolean publishImmediately
    ) {}

    public record EvaluationDashboardStats(
            long totalAssignedStudents,
            long totalSubmissions,
            long pendingEvaluation,
            long evaluatedSubmissions,
            long passedStudents,
            long failedStudents
    ) {}

    public record SubmissionRowDto(
            Long attemptId,
            Long quizId,
            String quizName,
            String courseName,
            Long studentId,
            String studentName,
            String studentEmail,
            LocalDateTime submissionDate,
            Double autoGradedMarks,
            Double manualMarks,
            Double finalMarks,
            Double totalMarks,
            Double percentage,
            AttemptStatus attemptStatus,
            EvaluationStatus evaluationStatus,
            ResultStatus resultStatus,
            Boolean passed,
            String certificateId
    ) {}

    public record PublicCertificateVerificationResponse(
            String certificateId,
            String studentName,
            String courseName,
            String assessmentName,
            LocalDateTime issueDate,
            LocalDateTime completionDate,
            LocalDateTime expiresAt,
            String issuingTeacher,
            CertificateStatus status,
            String statusReason
    ) {}

    public record StudentCertificateCard(
            String certificateId,
            Long attemptId,
            Long quizId,
            String assessmentName,
            String courseName,
            String teacherName,
            String finalScoreDisplay,
            Double finalPercentage,
            LocalDateTime completionDate,
            LocalDateTime issuedAt,
            LocalDateTime expiresAt,
            CertificateStatus status
    ) {}

    public record RevokeCertificateRequest(
            @NotBlank(message = "Revocation reason is required") String reason
    ) {}

    public record CertificateTemplateRequest(
            @NotBlank(message = "Template name is required") String name,
            String primaryColor,
            String accentColor,
            String issuerName,
            String subtitleText,
            String signatureTitle,
            Boolean isDefault
    ) {}

    public record AssessmentPolicyRequest(
            Integer defaultPassingPercent,
            Integer defaultMaxAttempts,
            Integer certificateExpiryDays,
            Boolean allowStudentReviewAfterPublish,
            Boolean autoIssueCertificateOnPublish,
            Boolean requireAdminApprovalBeforePublish
    ) {}
}
