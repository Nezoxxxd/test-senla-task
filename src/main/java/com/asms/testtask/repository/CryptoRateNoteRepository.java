package com.asms.testtask.repository;

import com.asms.testtask.entity.CryptoRateNote;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CryptoRateNoteRepository extends JpaRepository<CryptoRateNote, UUID> {

    Optional<CryptoRateNote> findFirstBySymbolOrderByFetchedAtDesc(String symbol);

    @Query(
            value = """
                            SELECT ROUND(AVG(price),8)
                            FROM rates_journal
                            WHERE symbol = :symbol
                            AND fetched_at BETWEEN :from AND :to
                    """,
            nativeQuery = true
    )
    Optional<BigDecimal> findAveragePriceBySymbolAndPeriod(
            @Param("symbol") String symbol,
            @Param("from") Instant from,
            @Param("to") Instant to
    );

    Page<CryptoRateNote> findAllBySymbolAndFetchedAtBetween(
            String symbol,
            Instant from,
            Instant to,
            Pageable pageable
    );

    Optional<CryptoRateNote> findFirstBySymbolAndFetchedAtBetweenOrderByFetchedAtAsc(
            String symbol,
            Instant from,
            Instant to
    );

    Optional<CryptoRateNote> findFirstBySymbolAndFetchedAtBetweenOrderByFetchedAtDesc(
            String symbol,
            Instant from,
            Instant to
    );
}
