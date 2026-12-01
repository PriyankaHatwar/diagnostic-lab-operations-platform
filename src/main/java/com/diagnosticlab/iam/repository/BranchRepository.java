
package com.diagnosticlab.iam.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.diagnosticlab.iam.domain.Branch;

public interface BranchRepository extends JpaRepository<Branch, Long> {

    boolean existsByOrganization_IdAndCode(Long organizationId, String code);
    boolean existsByOrganization_IdAndCodeAndIdNot(
            Long organizationId,
            String code,
            Long branchId
    );

    List<Branch> findAllByOrganization_Id(Long organizationId);

    Optional<Branch> findByIdAndOrganization_Id(Long branchId, Long organizationId);
}
