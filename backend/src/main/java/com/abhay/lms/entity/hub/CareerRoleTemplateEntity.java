package com.abhay.lms.entity.hub;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
        name = "career_roles",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_career_role_key", columnNames = "role_key")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CareerRoleTemplateEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "role_key", nullable = false, unique = true, length = 80)
    private String roleKey;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(nullable = false, length = 120)
    private String track;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "required_skills_csv", columnDefinition = "TEXT", nullable = false)
    private String requiredSkillsCsv; // e.g., "Java:80,Spring Boot:80,React:75,PostgreSQL:75,Docker:70"

    @Column(name = "interview_topics_json", columnDefinition = "TEXT")
    private String interviewTopicsJson;
}
