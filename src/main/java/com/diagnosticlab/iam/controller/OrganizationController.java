
package com.diagnosticlab.iam.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

import com.diagnosticlab.iam.domain.Branch;
import com.diagnosticlab.iam.domain.Organization;

import com.diagnosticlab.iam.dto.BranchResponse;
import com.diagnosticlab.iam.dto.CreateBranchRequest;
import com.diagnosticlab.iam.dto.CreateOrganizationRequest;
import com.diagnosticlab.iam.dto.OrganizationResponse;
import com.diagnosticlab.iam.dto.UpdateBranchRequest;
import com.diagnosticlab.iam.dto.UpdateOrganizationRequest;

import com.diagnosticlab.iam.service.BranchService;
import com.diagnosticlab.iam.service.OrganizationService;

@RestController
@RequestMapping("/api/v1/organizations")
public class OrganizationController {

    private final OrganizationService organizationService;
    private final BranchService branchService;

    public OrganizationController(
            OrganizationService organizationService,
            BranchService branchService) {
        this.organizationService = organizationService;
        this.branchService = branchService;
    }

    @PostMapping
    public ResponseEntity<OrganizationResponse> createOrganization(
            @Valid @RequestBody CreateOrganizationRequest request) {

        Organization organization = new Organization();
        organization.setName(request.getName());
        organization.setCode(request.getCode());
        organization.setEmail(request.getEmail());
        organization.setPhone(request.getPhone());

        Organization savedOrganization =
                organizationService.createOrganization(organization);

        OrganizationResponse response = new OrganizationResponse(
                savedOrganization.getId(),
                savedOrganization.getName(),
                savedOrganization.getCode(),
                savedOrganization.getEmail(),
                savedOrganization.getPhone(),
                savedOrganization.getStatus(),
                savedOrganization.getCreatedAt()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{organizationId}")
    public ResponseEntity<OrganizationResponse> getOrganization(
            @PathVariable Long organizationId) {

        Organization organization =
                organizationService.getOrganization(organizationId);

        OrganizationResponse response = new OrganizationResponse(
                organization.getId(),
                organization.getName(),
                organization.getCode(),
                organization.getEmail(),
                organization.getPhone(),
                organization.getStatus(),
                organization.getCreatedAt()
        );

        return ResponseEntity.ok(response);
    }

    @PutMapping("/{organizationId}")
    public ResponseEntity<OrganizationResponse> updateOrganization(
            @PathVariable Long organizationId,
            @Valid @RequestBody UpdateOrganizationRequest request) {

        Organization organization =
                organizationService.updateOrganization(organizationId, request);

        OrganizationResponse response = new OrganizationResponse(
                organization.getId(),
                organization.getName(),
                organization.getCode(),
                organization.getEmail(),
                organization.getPhone(),
                organization.getStatus(),
                organization.getCreatedAt()
        );

        return ResponseEntity.ok(response);
    }

    @PostMapping("/{organizationId}/branches")
    public ResponseEntity<BranchResponse> createBranch(
            @PathVariable Long organizationId,
            @Valid @RequestBody CreateBranchRequest request) {

        Branch branch = new Branch();
        branch.setName(request.getName());
        branch.setCode(request.getCode());
        branch.setAddressLine1(request.getAddressLine1());
        branch.setAddressLine2(request.getAddressLine2());
        branch.setCity(request.getCity());
        branch.setState(request.getState());
        branch.setPincode(request.getPincode());

        Branch savedBranch =
                branchService.createBranch(organizationId, branch);

        BranchResponse response = new BranchResponse(
                savedBranch.getId(),
                organizationId,
                savedBranch.getName(),
                savedBranch.getCode(),
                savedBranch.getAddressLine1(),
                savedBranch.getAddressLine2(),
                savedBranch.getCity(),
                savedBranch.getState(),
                savedBranch.getPincode(),
                savedBranch.getStatus(),
                savedBranch.getCreatedAt()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{organizationId}/branches")
    public ResponseEntity<List<BranchResponse>> getBranches(
            @PathVariable Long organizationId) {

        List<Branch> branches = branchService.getBranches(organizationId);

        List<BranchResponse> responses = branches.stream()
                .map(branch -> new BranchResponse(
                        branch.getId(),
                        organizationId,
                        branch.getName(),
                        branch.getCode(),
                        branch.getAddressLine1(),
                        branch.getAddressLine2(),
                        branch.getCity(),
                        branch.getState(),
                        branch.getPincode(),
                        branch.getStatus(),
                        branch.getCreatedAt()))
                .toList();

        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{organizationId}/branches/{branchId}")
    public ResponseEntity<BranchResponse> getBranch(
            @PathVariable Long organizationId,
            @PathVariable Long branchId) {

        Branch branch = branchService.getBranch(organizationId, branchId);

        BranchResponse response = new BranchResponse(
                branch.getId(),
                organizationId,
                branch.getName(),
                branch.getCode(),
                branch.getAddressLine1(),
                branch.getAddressLine2(),
                branch.getCity(),
                branch.getState(),
                branch.getPincode(),
                branch.getStatus(),
                branch.getCreatedAt()
        );

        return ResponseEntity.ok(response);
    }

    @PutMapping("/{organizationId}/branches/{branchId}")
    public ResponseEntity<BranchResponse> updateBranch(
            @PathVariable Long organizationId,
            @PathVariable Long branchId,
            @Valid @RequestBody UpdateBranchRequest request) {

        Branch branch = branchService.updateBranch(
                organizationId, branchId, request);

        BranchResponse response = new BranchResponse(
                branch.getId(),
                organizationId,
                branch.getName(),
                branch.getCode(),
                branch.getAddressLine1(),
                branch.getAddressLine2(),
                branch.getCity(),
                branch.getState(),
                branch.getPincode(),
                branch.getStatus(),
                branch.getCreatedAt()
        );

        return ResponseEntity.ok(response);
    }
}
