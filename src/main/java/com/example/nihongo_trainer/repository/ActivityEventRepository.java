package com.example.nihongo_trainer.repository;

import com.example.nihongo_trainer.entity.ActivityEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ActivityEventRepository extends JpaRepository<ActivityEvent, Long> {

    @Query(value = """
            SELECT DATE(created_at) AS day, SUM(xp_delta) AS xp_sum
            FROM activity_event
            WHERE created_at >= :since
            GROUP BY DATE(created_at)
            ORDER BY day
            """, nativeQuery = true)
    List<Object[]> sumXpByDay(@Param("since") LocalDateTime since);

    @Query(value = """
            SELECT activity_type AS type, SUM(xp_delta) AS xp_sum
            FROM activity_event
            WHERE created_at >= :since
            GROUP BY activity_type
            """, nativeQuery = true)
    List<Object[]> sumXpByType(@Param("since") LocalDateTime since);

    @Query(value = """
            SELECT activity_type AS type, SUM(xp_delta) AS xp_sum
            FROM activity_event
            GROUP BY activity_type
            """, nativeQuery = true)
    List<Object[]> sumXpByTypeAllTime();
}
