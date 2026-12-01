package com.diagnosticlab.iam.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.diagnosticlab.common.exception.DuplicateBranchCodeException;
import com.diagnosticlab.iam.domain.Branch;
import com.diagnosticlab.iam.domain.Organization;
import com.diagnosticlab.iam.repository.BranchRepository;
import com.diagnosticlab.iam.repository.OrganizationRepository;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;
import com.diagnosticlab.common.exception.OrganizationNotFoundException;

@Service
public class BranchService {

    private final BranchRepository branchRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationService organizationService;

    public BranchService(
            BranchRepository branchRepository,
            OrganizationRepository organizationRepository,
            OrganizationService organizationService) {

        this.branchRepository = branchRepository;
        this.organizationRepository = organizationRepository;
        this.organizationService = organizationService;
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
        return branchRepository.save(branch);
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
            com.diagnosticlab.iam.dto.UpdateBranchRequest request) {

        // 1. Verify organization admin access
        organizationService.verifyOrganizationAdmin(organizationId);

        // 2. Find branch inside the requested organization
        Branch branch = branchRepository
                .findByIdAndOrganization_Id(branchId, organizationId)
                .orElseThrow(() ->
                        new OrganizationNotFoundException(
                                "Branch not found in this organization."));

        // 3. Check duplicate code, excluding the current branch
        if (branchRepository.existsByOrganization_IdAndCodeAndIdNot(
                organizationId, request.getCode(), branchId)) {
            throw new DuplicateBranchCodeException(
                    "Branch code already exists in this organization.");
        }

        // 4. Update branch fields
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

        // 5. Save updated branch
        return branchRepository.save(branch);
    }
}