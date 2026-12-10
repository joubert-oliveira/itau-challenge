package com.example.people.infrastructure.persistence.position;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface PositionJpaRepository extends JpaRepository<PositionJpaEntity, UUID> {

    boolean existsByTitleKeyAndLevel(String titleKey, String level);
}
