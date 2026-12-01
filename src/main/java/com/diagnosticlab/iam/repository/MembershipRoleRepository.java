
package com.diagnosticlab.iam.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.diagnosticlab.iam.domain.MembershipRole;

public interface MembershipRoleRepository
        extends JpaRepository<MembershipRole, Long> {

    boolean existsByMembershipIdAndRoleId(
            Long membershipId, Long roleId);
}
