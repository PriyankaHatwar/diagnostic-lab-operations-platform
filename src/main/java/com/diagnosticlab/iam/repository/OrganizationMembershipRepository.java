
package com.diagnosticlab.iam.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.diagnosticlab.iam.domain.OrganizationMembership;

public interface OrganizationMembershipRepository
        extends JpaRepository<OrganizationMembership, Long> {

    boolean existsByOrganizationIdAndUserId(
            Long organizationId, Long userId);

    boolean existsByOrganizationIdAndUserIdAndStatus(
            Long organizationId, Long userId, String status);

    Optional<OrganizationMembership> findByOrganizationIdAndUserIdAndStatus(
            Long organizationId, Long userId, String status);

    List<OrganizationMembership> findByUserId(Long userId);
}
