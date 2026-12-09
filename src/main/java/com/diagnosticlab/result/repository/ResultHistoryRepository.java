package com.diagnosticlab.result.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.diagnosticlab.result.domain.ResultHistory;

public interface ResultHistoryRepository
        extends JpaRepository<ResultHistory, Long> {

    List<ResultHistory> findAllByTestResultIdAndOrganizationIdOrderByChangedAtDesc(
            Long testResultId,
            Long organizationId);
}