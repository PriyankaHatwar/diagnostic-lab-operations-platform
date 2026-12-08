
package com.diagnosticlab.sample.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.diagnosticlab.sample.domain.Sample;

public interface SampleRepository extends JpaRepository<Sample, Long> {

    boolean existsByOrganizationIdAndSampleCode(
            Long organizationId, String sampleCode);

    Optional<Sample> findByIdAndOrganizationId(
            Long sampleId, Long organizationId);

    List<Sample> findAllByOrderIdAndOrganizationId(
            Long orderId, Long organizationId);

    List<Sample> findAllByOrganizationId(
            Long organizationId);
}
