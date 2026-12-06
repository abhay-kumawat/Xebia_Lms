package com.abhay.lms.config;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

/**
 * Ensures pre-existing non-empty PostgreSQL `users` tables receive the new
 * Google OAuth & RBAC NOT NULL columns with safe defaults before Hibernate
 * executes `ddl-auto=update`.
 */
@Component
public class PostgresAuthSchemaMigrator implements BeanPostProcessor {

    private volatile boolean migrated = false;

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        if (bean instanceof DataSource dataSource && !migrated) {
            migrated = true;
            migrateIfPostgres(dataSource);
        }
        return bean;
    }

    private void migrateIfPostgres(DataSource dataSource) {
        try (Connection conn = dataSource.getConnection()) {
            String product = conn.getMetaData().getDatabaseProductName();
            if (product == null || !product.toLowerCase().contains("postgresql")) {
                return;
            }

            boolean usersTableExists = false;
            try (PreparedStatement ps = conn.prepareStatement("SELECT to_regclass('users') IS NOT NULL");
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    usersTableExists = rs.getBoolean(1);
                }
            }
            if (!usersTableExists) {
                return;
            }

            boolean assignedPortalWasMissing = !columnExists(conn, "users", "assigned_portal");
            boolean fullNameWasMissing = !columnExists(conn, "users", "full_name");

            try (Statement st = conn.createStatement()) {
                st.execute("ALTER TABLE users ADD COLUMN IF NOT EXISTS google_id VARCHAR(255)");
                st.execute("ALTER TABLE users ADD COLUMN IF NOT EXISTS full_name VARCHAR(255) NOT NULL DEFAULT 'LMS User'");
                st.execute("ALTER TABLE users ADD COLUMN IF NOT EXISTS profile_picture VARCHAR(1000)");
                st.execute("ALTER TABLE users ADD COLUMN IF NOT EXISTS role VARCHAR(32) NOT NULL DEFAULT 'STUDENT'");
                st.execute("ALTER TABLE users ADD COLUMN IF NOT EXISTS assigned_portal VARCHAR(32) NOT NULL DEFAULT 'STUDENT'");
                st.execute("ALTER TABLE users ADD COLUMN IF NOT EXISTS account_status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE'");
                st.execute("ALTER TABLE users ADD COLUMN IF NOT EXISTS portal_access_revoked BOOLEAN NOT NULL DEFAULT FALSE");
                st.execute("ALTER TABLE users ADD COLUMN IF NOT EXISTS email_verified BOOLEAN NOT NULL DEFAULT FALSE");
                st.execute("ALTER TABLE users ADD COLUMN IF NOT EXISTS password_hash VARCHAR(255)");
                st.execute("ALTER TABLE users ADD COLUMN IF NOT EXISTS created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP");
                st.execute("ALTER TABLE users ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP");
                st.execute("ALTER TABLE users ADD COLUMN IF NOT EXISTS last_login_at TIMESTAMP");

                // Normalize legacy lowercase roles if any exist
                st.execute("""
                    UPDATE users
                    SET role = CASE
                        WHEN UPPER(role) IN ('STUDENT', 'TEACHER', 'ADMIN') THEN UPPER(role)
                        ELSE 'STUDENT'
                    END
                    WHERE role IS NULL OR role NOT IN ('STUDENT', 'TEACHER', 'ADMIN')
                    """);

                if (assignedPortalWasMissing) {
                    st.execute("""
                        UPDATE users
                        SET assigned_portal = CASE
                            WHEN UPPER(role) = 'ADMIN' THEN 'ADMIN'
                            WHEN UPPER(role) = 'TEACHER' THEN 'TEACHER'
                            ELSE 'STUDENT'
                        END
                        """);
                }

                if (fullNameWasMissing && columnExists(conn, "users", "name")) {
                    st.execute("UPDATE users SET full_name = COALESCE(NULLIF(TRIM(name), ''), email) WHERE full_name = 'LMS User'");
                } else if (fullNameWasMissing) {
                    st.execute("UPDATE users SET full_name = SPLIT_PART(email, '@', 1) WHERE full_name = 'LMS User' AND email IS NOT NULL");
                }

                // Relax NOT NULL on legacy columns (e.g. `name`, `password`) not mapped by UserEntity
                relaxLegacyNotNullColumns(conn, st);
            }
            System.out.println("[PostgresAuthSchemaMigrator] Verified/migrated users table columns cleanly.");
            migrateQuizzesTables(conn);
            migrateCourseBuilderTables(conn);
        } catch (Exception e) {
            System.err.println("[PostgresAuthSchemaMigrator] Pre-migration warning: " + e.getMessage());
        }
    }

    private void migrateQuizzesTables(Connection conn) {
        try (Statement st = conn.createStatement()) {
            if (tableExists(conn, "quizzes")) {
                st.execute("ALTER TABLE quizzes ADD COLUMN IF NOT EXISTS course_id BIGINT");
                st.execute("ALTER TABLE quizzes ADD COLUMN IF NOT EXISTS teacher_id BIGINT");
                st.execute("ALTER TABLE quizzes ADD COLUMN IF NOT EXISTS teacher_name VARCHAR(200)");
                st.execute("ALTER TABLE quizzes ADD COLUMN IF NOT EXISTS description TEXT");
                st.execute("ALTER TABLE quizzes ADD COLUMN IF NOT EXISTS instructions TEXT");
                st.execute("ALTER TABLE quizzes ADD COLUMN IF NOT EXISTS passing_marks INTEGER");
                st.execute("ALTER TABLE quizzes ADD COLUMN IF NOT EXISTS max_attempts INTEGER NOT NULL DEFAULT 1");
                st.execute("ALTER TABLE quizzes ADD COLUMN IF NOT EXISTS start_date TIMESTAMP");
                st.execute("ALTER TABLE quizzes ADD COLUMN IF NOT EXISTS due_date_ts TIMESTAMP");
                st.execute("ALTER TABLE quizzes ADD COLUMN IF NOT EXISTS status VARCHAR(32) NOT NULL DEFAULT 'PUBLISHED'");
                st.execute("ALTER TABLE quizzes ADD COLUMN IF NOT EXISTS certificate_enabled BOOLEAN NOT NULL DEFAULT TRUE");
                st.execute("ALTER TABLE quizzes ADD COLUMN IF NOT EXISTS certificate_template_id BIGINT");
                st.execute("ALTER TABLE quizzes ADD COLUMN IF NOT EXISTS randomize_questions BOOLEAN NOT NULL DEFAULT FALSE");
                st.execute("ALTER TABLE quizzes ADD COLUMN IF NOT EXISTS randomize_options BOOLEAN NOT NULL DEFAULT FALSE");
                st.execute("ALTER TABLE quizzes ADD COLUMN IF NOT EXISTS show_explanations BOOLEAN NOT NULL DEFAULT TRUE");
                st.execute("ALTER TABLE quizzes ADD COLUMN IF NOT EXISTS allow_review_after_publish BOOLEAN NOT NULL DEFAULT TRUE");
                st.execute("ALTER TABLE quizzes ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP");
            }
            if (tableExists(conn, "quiz_questions")) {
                st.execute("ALTER TABLE quiz_questions ADD COLUMN IF NOT EXISTS question_type VARCHAR(32) NOT NULL DEFAULT 'MCQ'");
                st.execute("ALTER TABLE quiz_questions ADD COLUMN IF NOT EXISTS order_index INTEGER NOT NULL DEFAULT 0");
                st.execute("ALTER TABLE quiz_questions ADD COLUMN IF NOT EXISTS instructions TEXT");
                st.execute("ALTER TABLE quiz_questions ADD COLUMN IF NOT EXISTS attachment_url VARCHAR(1000)");
                st.execute("ALTER TABLE quiz_questions ADD COLUMN IF NOT EXISTS correct_answer_text TEXT");
                // Allow non-MCQ question types (SHORT_ANSWER / LONG_ANSWER / FILE_UPLOAD)
                for (String legacyCol : List.of("optiona", "optionb", "optionc", "optiond", "option_a", "option_b", "option_c", "option_d", "correct_answer")) {
                    if (columnExists(conn, "quiz_questions", legacyCol)) {
                        st.execute("ALTER TABLE quiz_questions ALTER COLUMN \"" + legacyCol + "\" DROP NOT NULL");
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[PostgresAuthSchemaMigrator] Quizzes table pre-migration warning: " + e.getMessage());
        }
    }

    private void migrateCourseBuilderTables(Connection conn) {
        try (Statement st = conn.createStatement()) {
            if (tableExists(conn, "courses")) {
                st.execute("ALTER TABLE courses ADD COLUMN IF NOT EXISTS creator_id BIGINT");
                st.execute("ALTER TABLE courses ADD COLUMN IF NOT EXISTS creator_email VARCHAR(255)");
                st.execute("ALTER TABLE courses ADD COLUMN IF NOT EXISTS instructor_name VARCHAR(200)");
                st.execute("ALTER TABLE courses ADD COLUMN IF NOT EXISTS course_status VARCHAR(32) NOT NULL DEFAULT 'DRAFT'");
                st.execute("ALTER TABLE courses ADD COLUMN IF NOT EXISTS visibility VARCHAR(24) NOT NULL DEFAULT 'PUBLIC'");
                st.execute("ALTER TABLE courses ADD COLUMN IF NOT EXISTS enrollment_mode VARCHAR(24) NOT NULL DEFAULT 'OPEN'");
                st.execute("ALTER TABLE courses ADD COLUMN IF NOT EXISTS start_date TIMESTAMP");
                st.execute("ALTER TABLE courses ADD COLUMN IF NOT EXISTS end_date TIMESTAMP");
                st.execute("ALTER TABLE courses ADD COLUMN IF NOT EXISTS enrollment_limit INTEGER");
                st.execute("ALTER TABLE courses ADD COLUMN IF NOT EXISTS certificate_enabled BOOLEAN NOT NULL DEFAULT TRUE");
                st.execute("ALTER TABLE courses ADD COLUMN IF NOT EXISTS certificate_template_id BIGINT");
                st.execute("ALTER TABLE courses ADD COLUMN IF NOT EXISTS completion_criteria VARCHAR(32) NOT NULL DEFAULT 'ALL_LESSONS'");
                st.execute("ALTER TABLE courses ADD COLUMN IF NOT EXISTS min_completion_percent INTEGER NOT NULL DEFAULT 100");
                st.execute("ALTER TABLE courses ADD COLUMN IF NOT EXISTS scheduled_publish_at TIMESTAMP");
                st.execute("ALTER TABLE courses ADD COLUMN IF NOT EXISTS published_at TIMESTAMP");
                st.execute("ALTER TABLE courses ADD COLUMN IF NOT EXISTS archived_at TIMESTAMP");
                st.execute("ALTER TABLE courses ADD COLUMN IF NOT EXISTS approved_by_id BIGINT");
                st.execute("ALTER TABLE courses ADD COLUMN IF NOT EXISTS approved_at TIMESTAMP");
                st.execute("ALTER TABLE courses ADD COLUMN IF NOT EXISTS rejection_reason TEXT");
                st.execute("ALTER TABLE courses ADD COLUMN IF NOT EXISTS version_number INTEGER NOT NULL DEFAULT 1");

                // Preserve visibility of existing published courses
                st.execute("UPDATE courses SET course_status = 'PUBLISHED' WHERE is_published = TRUE AND course_status = 'DRAFT'");
            }
            if (tableExists(conn, "assessment_policies")) {
                st.execute("ALTER TABLE assessment_policies ADD COLUMN IF NOT EXISTS require_admin_approval_for_course BOOLEAN NOT NULL DEFAULT FALSE");
            }
            if (tableExists(conn, "issued_certificates")) {
                st.execute("ALTER TABLE issued_certificates ADD COLUMN IF NOT EXISTS course_id BIGINT");
                st.execute("ALTER TABLE issued_certificates ADD COLUMN IF NOT EXISTS certificate_type VARCHAR(32) NOT NULL DEFAULT 'QUIZ'");
                for (String nullableCol : List.of("attempt_id", "result_id", "quiz_id")) {
                    if (columnExists(conn, "issued_certificates", nullableCol)) {
                        st.execute("ALTER TABLE issued_certificates ALTER COLUMN \"" + nullableCol + "\" DROP NOT NULL");
                    }
                }
            }
            if (tableExists(conn, "lms_notifications")) {
                st.execute("ALTER TABLE lms_notifications DROP CONSTRAINT IF EXISTS lms_notifications_type_check");
                st.execute("ALTER TABLE lms_notifications ALTER COLUMN type TYPE VARCHAR(40)");
            }
        } catch (Exception e) {
            System.err.println("[PostgresAuthSchemaMigrator] Course builder pre-migration warning: " + e.getMessage());
        }
    }

    private boolean tableExists(Connection conn, String table) {
        try (PreparedStatement ps = conn.prepareStatement("SELECT to_regclass(?) IS NOT NULL")) {
            ps.setString(1, table);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        } catch (Exception e) {
            return false;
        }
    }

    private void relaxLegacyNotNullColumns(Connection conn, Statement st) {
        var managedColumns = java.util.Set.of(
                "id", "google_id", "full_name", "email", "profile_picture",
                "role", "assigned_portal", "account_status", "portal_access_revoked",
                "email_verified", "password_hash", "created_at", "updated_at", "last_login_at"
        );
        String sql = "SELECT column_name FROM information_schema.columns WHERE table_schema = current_schema() AND table_name = 'users' AND is_nullable = 'NO'";
        java.util.List<String> toRelax = new java.util.ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String col = rs.getString(1);
                if (col != null && !managedColumns.contains(col.toLowerCase())) {
                    toRelax.add(col);
                }
            }
        } catch (Exception e) {
            System.err.println("[PostgresAuthSchemaMigrator] Could not inspect legacy columns: " + e.getMessage());
        }

        for (String col : toRelax) {
            try {
                st.execute("ALTER TABLE users ALTER COLUMN \"" + col.replace("\"", "\"\"") + "\" DROP NOT NULL");
                System.out.println("[PostgresAuthSchemaMigrator] Relaxed legacy NOT NULL constraint on users." + col);
            } catch (Exception e) {
                System.err.println("[PostgresAuthSchemaMigrator] Failed to relax users." + col + ": " + e.getMessage());
            }
        }
    }

    private boolean columnExists(Connection conn, String table, String column) {
        String sql = "SELECT 1 FROM information_schema.columns WHERE table_schema = current_schema() AND table_name = ? AND column_name = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, table);
            ps.setString(2, column);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (Exception e) {
            return false;
        }
    }
}
