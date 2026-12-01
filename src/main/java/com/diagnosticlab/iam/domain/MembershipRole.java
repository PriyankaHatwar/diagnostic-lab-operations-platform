
package com.diagnosticlab.iam.domain;

import jakarta.persistence.*;

@Entity
@Table(
    name = "membership_roles",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_membership_roles",
            columnNames = {"membership_id", "role_id"}
        )
    }
)
public class MembershipRole {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "membership_id", nullable = false)
    private Long membershipId;

    @Column(name = "role_id", nullable = false)
    private Long roleId;

    public MembershipRole() {
    }

    public Long getId() {
        return id;
    }

    public Long getMembershipId() {
        return membershipId;
    }

    public void setMembershipId(Long membershipId) {
        this.membershipId = membershipId;
    }

    public Long getRoleId() {
        return roleId;
    }

    public void setRoleId(Long roleId) {
        this.roleId = roleId;
    }
}
