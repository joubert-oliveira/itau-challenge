package com.example.people.infrastructure.persistence.outbox;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface OutboxJpaRepository extends JpaRepository<OutboxJpaEntity, UUID> {

    List<OutboxJpaEntity> findByPublishedAtIsNullOrderByOccurredAtAscIdAsc(Limit limit);

    @Modifying
    @Query("update OutboxJpaEntity o set o.publishedAt = :publishedAt where o.id in :ids")
    int markPublished(@Param("ids") List<UUID> ids, @Param("publishedAt") Instant publishedAt);
}
