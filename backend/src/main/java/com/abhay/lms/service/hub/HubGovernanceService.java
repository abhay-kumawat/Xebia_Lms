package com.abhay.lms.service.hub;

import com.abhay.lms.dto.hub.HubDtos.AiFeatureConfigDto;
import com.abhay.lms.entity.hub.AiFeatureConfigEntity;
import com.abhay.lms.entity.hub.CareerRoleTemplateEntity;
import com.abhay.lms.repository.hub.AiFeatureConfigRepository;
import com.abhay.lms.repository.hub.CareerRoleTemplateRepository;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import com.abhay.lms.service.AuditLogService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class HubGovernanceService {

    private static final String DEFAULT_KEY = "PLATFORM_DEFAULT";

    private final AiFeatureConfigRepository configRepository;
    private final CareerRoleTemplateRepository roleTemplateRepository;
    private final AuditLogService auditLogService;

    public HubGovernanceService(
            AiFeatureConfigRepository configRepository,
            CareerRoleTemplateRepository roleTemplateRepository,
            AuditLogService auditLogService
    ) {
        this.configRepository = configRepository;
        this.roleTemplateRepository = roleTemplateRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public AiFeatureConfigEntity getOrCreateAiConfig() {
        return configRepository.findByConfigKey(DEFAULT_KEY).orElseGet(() ->
                configRepository.save(AiFeatureConfigEntity.builder()
                        .configKey(DEFAULT_KEY)
                        .assistantEnabled(true)
                        .socraticModeEnabled(true)
                        .knowledgeGraphEnabled(true)
                        .challengeArenaEnabled(true)
                        .careerReadinessEnabled(true)
                        .teacherContentAiEnabled(true)
                        .strictLmsGrounding(true)
                        .maxDailyAssistantQueries(60)
                        .build()));
    }

    public AiFeatureConfigDto getAiConfigDto() {
        return toDto(getOrCreateAiConfig());
    }

    @Transactional
    public AiFeatureConfigDto updateAiConfig(AiFeatureConfigDto req, AuthenticatedUserPrincipal admin) {
        AiFeatureConfigEntity cfg = getOrCreateAiConfig();
        cfg.setAssistantEnabled(req.assistantEnabled());
        cfg.setSocraticModeEnabled(req.socraticModeEnabled());
        cfg.setKnowledgeGraphEnabled(req.knowledgeGraphEnabled());
        cfg.setChallengeArenaEnabled(req.challengeArenaEnabled());
        cfg.setCareerReadinessEnabled(req.careerReadinessEnabled());
        cfg.setTeacherContentAiEnabled(req.teacherContentAiEnabled());
        cfg.setStrictLmsGrounding(req.strictLmsGrounding());
        cfg.setMaxDailyAssistantQueries(Math.max(5, Math.min(req.maxDailyAssistantQueries(), 500)));
        cfg.setUpdatedById(admin != null ? admin.id() : null);
        AiFeatureConfigEntity saved = configRepository.save(cfg);

        auditLogService.log(
                admin,
                "UPDATE_AI_HUB_CONFIG",
                "AiFeatureConfig",
                saved.getConfigKey(),
                String.format("assistant=%s, socratic=%s, kg=%s, challenges=%s, career=%s, strictGrounding=%s",
                        saved.getAssistantEnabled(), saved.getSocraticModeEnabled(),
                        saved.getKnowledgeGraphEnabled(), saved.getChallengeArenaEnabled(),
                        saved.getCareerReadinessEnabled(), saved.getStrictLmsGrounding())
        );
        return toDto(saved);
    }

    @Transactional
    public List<CareerRoleTemplateEntity> ensureDefaultCareerRoles() {
        List<CareerRoleTemplateEntity> existing = roleTemplateRepository.findAll();
        if (!existing.isEmpty()) {
            return existing;
        }
        List<CareerRoleTemplateEntity> defaults = List.of(
                CareerRoleTemplateEntity.builder()
                        .roleKey("fullstack-engineer")
                        .title("Full-Stack Enterprise Engineer")
                        .track("Software Engineering")
                        .description("Builds production web platforms with Java/Spring Boot, React, REST APIs, PostgreSQL, and CI/CD.")
                        .requiredSkillsCsv("Java:80,Spring Boot:80,React:75,PostgreSQL:75,REST API:75,Docker:65,Git:70")
                        .interviewTopicsJson("[\"REST API Idempotency & Security\",\"Spring Data JPA Query Tuning\",\"React State & Rendering Performance\",\"PostgreSQL Indexing & Transactions\"]")
                        .build(),
                CareerRoleTemplateEntity.builder()
                        .roleKey("cloud-devops-architect")
                        .title("Cloud & DevOps Architect")
                        .track("Cloud & Platform")
                        .description("Designs resilient containerized workloads across AWS/Kubernetes with IaC and automated delivery.")
                        .requiredSkillsCsv("Kubernetes:80,Docker:80,AWS:80,CI/CD:75,Terraform:70,Linux:75,Zero Trust:70")
                        .interviewTopicsJson("[\"Kubernetes Scheduling & Pod Probes\",\"CI/CD Blue-Green & Canary Rollouts\",\"AWS VPC & IAM Least Privilege\",\"Observability & SLO Alerting\"]")
                        .build(),
                CareerRoleTemplateEntity.builder()
                        .roleKey("generative-ai-engineer")
                        .title("Generative AI & RAG Engineer")
                        .track("Applied AI")
                        .description("Builds grounded enterprise AI workflows, evaluation pipelines, and Python/LLM microservices.")
                        .requiredSkillsCsv("Python:80,Generative AI:80,RAG:75,Prompt Engineering:75,REST API:70,SQL:65,Docker:65")
                        .interviewTopicsJson("[\"RAG Retrieval Chunking & Grounding\",\"LLM Evaluation & Hallucination Guardrails\",\"Vector Indexing & Hybrid Search\",\"Prompt Injection & Access Control\"]")
                        .build(),
                CareerRoleTemplateEntity.builder()
                        .roleKey("cybersecurity-iam-specialist")
                        .title("Cybersecurity & IAM Engineer")
                        .track("Security Engineering")
                        .description("Secures cloud identities, OAuth2/JWT flows, Zero-Trust boundaries, and API governance.")
                        .requiredSkillsCsv("Cybersecurity:80,Zero Trust:80,OAuth2:75,JWT:75,IAM:75,AWS:70,Linux:70")
                        .interviewTopicsJson("[\"OAuth2 Authorization Code + PKCE Flow\",\"JWT Signature & Key Rotation\",\"Zero-Trust Network Segmentation\",\"OWASP Top 10 API Mitigations\"]")
                        .build(),
                CareerRoleTemplateEntity.builder()
                        .roleKey("data-analytics-engineer")
                        .title("Data & Analytics Engineer")
                        .track("Data Platforms")
                        .description("Architects reliable SQL pipelines, Spark transformations, and analytical data models.")
                        .requiredSkillsCsv("SQL:85,PostgreSQL:80,Python:75,Data Engineering:75,Apache Spark:70,Kafka:65,Git:65")
                        .interviewTopicsJson("[\"Window Functions & Query Execution Plans\",\"Incremental CDC Pipelines\",\"Star Schema vs Normalized Modeling\",\"Streaming Backpressure in Kafka\"]")
                        .build()
        );
        return roleTemplateRepository.saveAll(defaults);
    }

    private AiFeatureConfigDto toDto(AiFeatureConfigEntity e) {
        return new AiFeatureConfigDto(
                Boolean.TRUE.equals(e.getAssistantEnabled()),
                Boolean.TRUE.equals(e.getSocraticModeEnabled()),
                Boolean.TRUE.equals(e.getKnowledgeGraphEnabled()),
                Boolean.TRUE.equals(e.getChallengeArenaEnabled()),
                Boolean.TRUE.equals(e.getCareerReadinessEnabled()),
                Boolean.TRUE.equals(e.getTeacherContentAiEnabled()),
                Boolean.TRUE.equals(e.getStrictLmsGrounding()),
                e.getMaxDailyAssistantQueries() != null ? e.getMaxDailyAssistantQueries() : 60,
                e.getUpdatedAt()
        );
    }
}
