
package com.diagnosticlab.result.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.diagnosticlab.result.domain.TestResult;

public interface TestResultRepository
        extends JpaRepository<TestResult, Long> {

    Optional<TestResult> findByIdAndOrganizationId(
            Long resultId,
            Long organizationId
    );

    Optional<TestResult> findByOrganizationIdAndOrderTestId(
            Long organizationId,
            Long orderTestId
    );

    boolean existsByOrganizationIdAndOrderTestId(
            Long organizationId,
            Long orderTestId
    );
}
