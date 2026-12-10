
package com.diagnosticlab.iam.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    @Query("""
            SELECT m.id
            FROM OrganizationMembership m
            WHERE m.organizationId = :organizationId
              AND m.status = 'ACTIVE'
              AND EXISTS (
                  SELECT mr.id
                  FROM MembershipRole mr, Role r
                  WHERE mr.membershipId = m.id
                    AND mr.roleId = r.id
                    AND r.name = :roleName
              )
              AND EXISTS (
                  SELECT u.id
                  FROM User u
                  WHERE u.id = m.userId
                    AND u.status = 'ACTIVE'
              )
            """)
    List<Long> findActiveMembershipIdsByOrganizationAndRole(
            @Param("organizationId") Long organizationId,
            @Param("roleName") String roleName
    );
}
