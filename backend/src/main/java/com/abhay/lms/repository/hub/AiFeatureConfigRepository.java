package com.abhay.lms.repository.hub;

import com.abhay.lms.entity.hub.AiFeatureConfigEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AiFeatureConfigRepository extends JpaRepository<AiFeatureConfigEntity, Long> {
    Optional<AiFeatureConfigEntity> findByConfigKey(String configKey);
}
