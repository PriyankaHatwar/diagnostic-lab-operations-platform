
package com.diagnosticlab.iam.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.diagnosticlab.iam.domain.Organization;

public interface OrganizationRepository
        extends JpaRepository<Organization, Long> {

    boolean existsByCode(String code);
}
