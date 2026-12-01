
package com.diagnosticlab.iam.domain;

import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(
    name = "organization_memberships",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_memberships_org_id_id",
            columnNames = {"organization_id", "id"}
        ),
        @UniqueConstraint(
            name = "uk_memberships_org_user",
            columnNames = {"organization_id", "user_id"}
        )
    }
)
public class OrganizationMembership {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "organization_id", nullable = false)
    private Long organizationId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "ACTIVE";

    @Column(name = "joined_at", nullable = false,
            insertable = false, updatable = false)
    private LocalDateTime joinedAt;

    public OrganizationMembership() {
    }

    public Long getId() {
        return id;
    }

    public Long getOrganizationId() {
        return organizationId;
    }

    public void setOrganizationId(Long organizationId) {
        this.organizationId = organizationId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }
}
