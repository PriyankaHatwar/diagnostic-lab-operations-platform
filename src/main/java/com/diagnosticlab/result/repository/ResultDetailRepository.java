
package com.diagnosticlab.result.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.diagnosticlab.result.domain.ResultDetail;

public interface ResultDetailRepository
        extends JpaRepository<ResultDetail, Long> {

    List<ResultDetail> findAllByTestResultIdAndOrganizationId(
            Long testResultId,
            Long organizationId
    );
}
