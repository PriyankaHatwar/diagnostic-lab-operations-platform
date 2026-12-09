
package com.diagnosticlab.report.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.diagnosticlab.report.domain.Report;

public interface ReportRepository
        extends JpaRepository<Report, Long> {

    Optional<Report> findByIdAndOrganizationId(
            Long reportId,
            Long organizationId
    );

    List<Report> findAllByOrganizationIdAndOrderIdOrderByVersionDesc(
            Long organizationId,
            Long orderId
    );

    Optional<Report> findTopByOrganizationIdAndOrderIdOrderByVersionDesc(
            Long organizationId,
            Long orderId
    );

    boolean existsByOrganizationIdAndOrderIdAndVersion(
            Long organizationId,
            Long orderId,
            Integer version
    );
}
