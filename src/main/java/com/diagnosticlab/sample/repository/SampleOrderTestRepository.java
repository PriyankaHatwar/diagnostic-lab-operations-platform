
package com.diagnosticlab.sample.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.diagnosticlab.sample.domain.SampleOrderTest;

public interface SampleOrderTestRepository
        extends JpaRepository<SampleOrderTest, Long> {

    boolean existsByOrganizationIdAndSampleIdAndOrderTestId(
            Long organizationId, Long sampleId, Long orderTestId);

    List<SampleOrderTest> findAllBySampleIdAndOrganizationId(
            Long sampleId, Long organizationId);

    List<SampleOrderTest> findAllByOrderIdAndOrganizationId(
            Long orderId, Long organizationId);
}
