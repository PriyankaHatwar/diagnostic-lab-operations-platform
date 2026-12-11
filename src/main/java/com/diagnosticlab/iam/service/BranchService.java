
package com.diagnosticlab.iam.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.diagnosticlab.audit.service.AuditService;
import com.diagnosticlab.common.exception.DuplicateBranchCodeException;
import com.diagnosticlab.common.exception.OrganizationNotFoundException;
import com.diagnosticlab.iam.domain.Branch;
import com.diagnosticlab.iam.domain.Organization;
import com.diagnosticlab.iam.dto.UpdateBranchRequest;
import com.diagnosticlab.iam.repository.BranchRepository;
import com.diagnosticlab.iam.repository.OrganizationRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

@Service
public class BranchService {

    private final BranchRepository branchRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationService organizationService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public BranchService(
            BranchRepository branchRepository,
            OrganizationRepository organizationRepository,
            OrganizationService organizationService,
            AuditService auditService,
            ObjectMapper objectMapper) {

        this.branchRepository = branchRepository;
        this.organizationRepository = organizationRepository;
        this.organizationService = organizationService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Branch createBranch(Long organizationId, Branch branch) {

        // Step 1: Verify organization admin access
        organizationService.verifyOrganizationAdmin(organizationId);

        // Step 2: Check duplicate branch code within organization
        if (branchRepository.existsByOrganization_IdAndCode(
                organizationId, branch.getCode())) {

            throw new DuplicateBranchCodeException(
                    "Branch code already exists in this organization.");
        }

        // Step 3: Fetch organization
        Organization organization = organizationRepository
                .findById(organizationId)
                .orElseThrow(() ->
                        new IllegalStateException("Organization not found."));

        // Step 4: Associate branch with organization
        branch.setOrganization(organization);

        // Step 5: Save branch
        Branch savedBranch = branchRepository.save(branch);

        // Step 6: Record audit event
        ObjectNode newValues = objectMapper.createObjectNode();
        newValues.put("name", savedBranch.getName());
        newValues.put("status", savedBranch.getStatus());

        auditService.record(
                organizationId,
                "BRANCH_CREATED",
                "BRANCH",
                savedBranch.getId(),
                null,
                newValues,
                null);

        return savedBranch;
    }

    @Transactional(readOnly = true)
    public List<Branch> getBranches(Long organizationId) {

        organizationService.verifyOrganizationAdmin(organizationId);

        return branchRepository.findAllByOrganization_Id(organizationId);
    }

    @Transactional(readOnly = true)
    public Branch getBranch(Long organizationId, Long branchId) {

        organizationService.verifyOrganizationAdmin(organizationId);

        return branchRepository
                .findByIdAndOrganization_Id(branchId, organizationId)
                .orElseThrow(() ->
                        new OrganizationNotFoundException(
                                "Branch not found in this organization."));
    }

    @Transactional
    public Branch updateBranch(
            Long organizationId,
            Long branchId,
            UpdateBranchRequest request) {

        // Step 1: Verify organization admin access
        organizationService.verifyOrganizationAdmin(organizationId);

        // Step 2: Find branch inside the requested organization
        Branch branch = branchRepository
                .findByIdAndOrganization_Id(branchId, organizationId)
                .orElseThrow(() ->
                        new OrganizationNotFoundException(
                                "Branch not found in this organization."));

        // Step 3: Capture old values before updating
        ObjectNode oldValues = objectMapper.createObjectNode();
        oldValues.put("name", branch.getName());
        oldValues.put("status", branch.getStatus());

        // Step 4: Check duplicate code, excluding the current branch
        if (branchRepository.existsByOrganization_IdAndCodeAndIdNot(
                organizationId, request.getCode(), branchId)) {

            throw new DuplicateBranchCodeException(
                    "Branch code already exists in this organization.");
        }

        // Step 5: Update branch fields
        branch.setName(request.getName());
        branch.setCode(request.getCode());
        branch.setAddressLine1(request.getAddressLine1());
        branch.setAddressLine2(request.getAddressLine2());
        branch.setCity(request.getCity());
        branch.setState(request.getState());
        branch.setPincode(request.getPincode());

        if (request.getStatus() != null) {
            branch.setStatus(request.getStatus());
        }

        // Step 6: Save updated branch
        Branch savedBranch = branchRepository.save(branch);

        // Step 7: Record audit event
        ObjectNode newValues = objectMapper.createObjectNode();
        newValues.put("name", savedBranch.getName());
        newValues.put("status", savedBranch.getStatus());

        auditService.record(
                organizationId,
                "BRANCH_UPDATED",
                "BRANCH",
                savedBranch.getId(),
                oldValues,
                newValues,
                null);

        return savedBranch;
    }
}
