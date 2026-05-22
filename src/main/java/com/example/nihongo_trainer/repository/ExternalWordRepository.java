package com.example.nihongo_trainer.repository;

import com.example.nihongo_trainer.entity.ExternalWord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface ExternalWordRepository extends JpaRepository<ExternalWord, Long> {
    Page<ExternalWord> findAll(Pageable pageable);

    Optional<ExternalWord> findFirstByGeneratedDate(LocalDate date);

    long countBySource(String source);

    Page<ExternalWord> findAllBySource(String source, Pageable pageable);

    Optional<ExternalWord> findFirstByJapanese(String japanese);
}
