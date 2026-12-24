package com.asms.testtask.repository;

import com.asms.testtask.entity.CryptoRateNote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface CryptoRateNoteRepository extends JpaRepository<CryptoRateNote, UUID> {
}
