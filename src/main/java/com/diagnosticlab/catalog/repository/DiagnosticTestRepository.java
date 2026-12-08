package com.diagnosticlab.catalog.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.diagnosticlab.catalog.domain.DiagnosticTest;

public interface DiagnosticTestRepository
        extends JpaRepository<DiagnosticTest, Long> {

    Optional<DiagnosticTest> findByIdAndOrganizationId(
        Long testId,
        Long organizationId
    );

    List<DiagnosticTest> findAllByOrganizationId(
        Long organizationId
    );

    boolean existsByOrganizationIdAndTestCode(
        Long organizationId,
        String testCode
    );
}