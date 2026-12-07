package com.abhay.lms.entity.hub;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
        name = "topic_edges",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_topic_edge_pair", columnNames = {"prerequisite_topic_id", "target_topic_id"})
        },
        indexes = {
                @Index(name = "idx_te_prereq", columnList = "prerequisite_topic_id"),
                @Index(name = "idx_te_target", columnList = "target_topic_id")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KnowledgeTopicEdgeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "prerequisite_topic_id", nullable = false)
    private KnowledgeTopicEntity prerequisiteTopic;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "target_topic_id", nullable = false)
    private KnowledgeTopicEntity targetTopic;

    @Column(name = "relation_type", nullable = false, length = 32)
    @Builder.Default
    private String relationType = "PREREQUISITE"; // PREREQUISITE, RELATED

    @Column(nullable = false)
    @Builder.Default
    private Double weight = 1.0;
}
