
package com.diagnosticlab.report.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.diagnosticlab.report.domain.ReportResultSnapshot;

public interface ReportResultSnapshotRepository
        extends JpaRepository<ReportResultSnapshot, Long> {

    List<ReportResultSnapshot>
            findAllByOrganizationIdAndReportIdOrderByIdAsc(
                    Long organizationId,
                    Long reportId
            );
}
