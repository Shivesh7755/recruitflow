package com.jpitstaffing.recruitflow.repository;

import com.jpitstaffing.recruitflow.entity.OutreachLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OutreachLogRepository extends JpaRepository<OutreachLog, Long> {

    boolean existsByCandidateIdAndJobId(Long candidateId, Long jobId);

    List<OutreachLog> findAllByOrderBySentAtDesc();
}
