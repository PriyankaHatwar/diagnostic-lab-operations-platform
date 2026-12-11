
package com.diagnosticlab.iam.service;

import java.util.List;
import java.util.Optional;

import com.diagnosticlab.audit.service.AuditService;
import com.diagnosticlab.common.exception.DuplicateBranchCodeException;
import com.diagnosticlab.common.exception.OrganizationAccessDeniedException;
import com.diagnosticlab.common.exception.OrganizationNotFoundException;
import com.diagnosticlab.iam.domain.Branch;
import com.diagnosticlab.iam.domain.Organization;
import com.diagnosticlab.iam.dto.UpdateBranchRequest;
import com.diagnosticlab.iam.repository.BranchRepository;
import com.diagnosticlab.iam.repository.OrganizationRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BranchServiceTest {

    @Mock
    private BranchRepository branchRepository;

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private OrganizationService organizationService;

    @Mock
    private AuditService auditService;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private BranchService branchService;

    // 1. Create branch successfully
    @Test
    void createBranch_shouldSaveBranchSuccessfully() {

        Long organizationId = 9L;

        Organization organization = new Organization();

        Branch branch = new Branch();
        branch.setName("Nashik Main Branch");
        branch.setCode("NASHIK06");

        ReflectionTestUtils.setField(branch, "id", 6L);

        when(organizationRepository.findById(organizationId))
                .thenReturn(Optional.of(organization));

        when(branchRepository.existsByOrganization_IdAndCode(
                organizationId, "NASHIK06"))
                .thenReturn(false);

        when(branchRepository.save(branch))
                .thenReturn(branch);

        Branch savedBranch = branchService.createBranch(
                organizationId, branch);

        assertSame(branch, savedBranch);
        assertEquals("Nashik Main Branch", savedBranch.getName());
        assertEquals("NASHIK06", savedBranch.getCode());
        assertSame(organization, savedBranch.getOrganization());

        verify(organizationService)
                .verifyOrganizationAdmin(organizationId);

        verify(branchRepository).save(branch);

        verify(auditService).record(
                eq(organizationId),
                eq("BRANCH_CREATED"),
                eq("BRANCH"),
                eq(6L),
                isNull(),
                any(JsonNode.class),
                isNull());
    }

    // 2. Reject duplicate branch code
    @Test
    void createBranch_shouldThrowExceptionWhenBranchCodeAlreadyExists() {

        Long organizationId = 9L;

        Branch branch = new Branch();
        branch.setCode("NASHIK06");

        when(branchRepository.existsByOrganization_IdAndCode(
                organizationId, "NASHIK06"))
                .thenReturn(true);

        assertThrows(
                DuplicateBranchCodeException.class,
                () -> branchService.createBranch(organizationId, branch));

        verify(branchRepository, never()).save(branch);
        verify(auditService, never()).record(
                any(), any(), any(), any(), any(), any(), any());
    }

    // 3. Reject unauthorized user
    @Test
    void createBranch_shouldRejectUnauthorizedUser() {

        Long organizationId = 9L;

        Branch branch = new Branch();
        branch.setCode("NASHIK06");

        doThrow(new OrganizationAccessDeniedException(
                "You do not have access to this organization."))
                .when(organizationService)
                .verifyOrganizationAdmin(organizationId);

        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> branchService.createBranch(organizationId, branch));

        verify(branchRepository, never()).save(branch);
        verify(auditService, never()).record(
                any(), any(), any(), any(), any(), any(), any());
    }

    // 4. Handle organization not found
    @Test
    void createBranch_shouldThrowExceptionWhenOrganizationNotFound() {

        Long organizationId = 9L;

        Branch branch = new Branch();
        branch.setCode("NASHIK06");

        when(branchRepository.existsByOrganization_IdAndCode(
                organizationId, "NASHIK06"))
                .thenReturn(false);

        when(organizationRepository.findById(organizationId))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> branchService.createBranch(organizationId, branch));

        verify(branchRepository, never()).save(branch);
        verify(auditService, never()).record(
                any(), any(), any(), any(), any(), any(), any());
    }

    // 5. Update branch successfully
    @Test
    void updateBranch_shouldUpdateBranchSuccessfully() {

        Long organizationId = 9L;
        Long branchId = 6L;

        Branch existingBranch = new Branch();
        ReflectionTestUtils.setField(existingBranch, "id", branchId);

        existingBranch.setName("Nashik Main Branch");
        existingBranch.setCode("NASHIK06");
        existingBranch.setCity("Nashik");
        existingBranch.setState("Maharashtra");
        existingBranch.setPincode("422005");

        UpdateBranchRequest request = new UpdateBranchRequest();
        request.setName("Nashik Main Branch Updated");
        request.setCode("NASHIK06");
        request.setAddressLine1("College Road Updated");
        request.setAddressLine2("");
        request.setCity("Nashik");
        request.setState("Maharashtra");
        request.setPincode("422005");
        request.setStatus("ACTIVE");

        when(branchRepository.findByIdAndOrganization_Id(
                branchId, organizationId))
                .thenReturn(Optional.of(existingBranch));

        when(branchRepository.existsByOrganization_IdAndCodeAndIdNot(
                organizationId, "NASHIK06", branchId))
                .thenReturn(false);

        when(branchRepository.save(existingBranch))
                .thenReturn(existingBranch);

        Branch updatedBranch = branchService.updateBranch(
                organizationId, branchId, request);

        assertSame(existingBranch, updatedBranch);
        assertEquals("Nashik Main Branch Updated", updatedBranch.getName());
        assertEquals("NASHIK06", updatedBranch.getCode());
        assertEquals("College Road Updated", updatedBranch.getAddressLine1());
        assertEquals("", updatedBranch.getAddressLine2());
        assertEquals("Nashik", updatedBranch.getCity());
        assertEquals("Maharashtra", updatedBranch.getState());
        assertEquals("422005", updatedBranch.getPincode());
        assertEquals("ACTIVE", updatedBranch.getStatus());

        verify(organizationService)
                .verifyOrganizationAdmin(organizationId);

        verify(branchRepository).save(existingBranch);

        verify(auditService).record(
                eq(organizationId),
                eq("BRANCH_UPDATED"),
                eq("BRANCH"),
                eq(branchId),
                any(JsonNode.class),
                any(JsonNode.class),
                isNull());
    }

    @Test
    void updateBranch_shouldThrowExceptionWhenDuplicateCodeExists() {

        Long organizationId = 9L;
        Long branchId = 6L;

        Branch existingBranch = new Branch();
        ReflectionTestUtils.setField(existingBranch, "id", branchId);
        existingBranch.setName("Nashik Main Branch");
        existingBranch.setCode("NASHIK06");

        UpdateBranchRequest request = new UpdateBranchRequest();
        request.setName("Updated Nashik Branch");
        request.setCode("NASHIK07");
        request.setCity("Nashik");
        request.setState("Maharashtra");
        request.setPincode("422005");

        when(branchRepository.findByIdAndOrganization_Id(
                branchId, organizationId))
                .thenReturn(Optional.of(existingBranch));

        when(branchRepository.existsByOrganization_IdAndCodeAndIdNot(
                organizationId, "NASHIK07", branchId))
                .thenReturn(true);

        assertThrows(
                DuplicateBranchCodeException.class,
                () -> branchService.updateBranch(
                        organizationId, branchId, request));

        verify(organizationService)
                .verifyOrganizationAdmin(organizationId);

        verify(branchRepository, never()).save(existingBranch);

        verify(auditService, never()).record(
                any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void updateBranch_shouldRejectUnauthorizedUser() {

        Long organizationId = 9L;
        Long branchId = 6L;

        UpdateBranchRequest request = new UpdateBranchRequest();
        request.setName("Updated Branch");
        request.setCode("NASHIK06");
        request.setCity("Nashik");
        request.setState("Maharashtra");
        request.setPincode("422005");

        doThrow(new OrganizationAccessDeniedException(
                "You do not have access to this organization."))
                .when(organizationService)
                .verifyOrganizationAdmin(organizationId);

        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> branchService.updateBranch(
                        organizationId, branchId, request));

        verify(branchRepository, never())
                .findByIdAndOrganization_Id(branchId, organizationId);

        verify(branchRepository, never()).save(any(Branch.class));

        verify(auditService, never()).record(
                any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void updateBranch_shouldThrowExceptionWhenBranchNotFound() {

        Long organizationId = 9L;
        Long branchId = 999L;

        UpdateBranchRequest request = new UpdateBranchRequest();
        request.setName("Updated Branch");
        request.setCode("NASHIK99");
        request.setCity("Nashik");
        request.setState("Maharashtra");
        request.setPincode("422005");

        when(branchRepository.findByIdAndOrganization_Id(
                branchId, organizationId))
                .thenReturn(Optional.empty());

        assertThrows(
                OrganizationNotFoundException.class,
                () -> branchService.updateBranch(
                        organizationId, branchId, request));

        verify(organizationService)
                .verifyOrganizationAdmin(organizationId);

        verify(branchRepository, never())
                .existsByOrganization_IdAndCodeAndIdNot(
                        organizationId, "NASHIK99", branchId);

        verify(branchRepository, never()).save(any(Branch.class));

        verify(auditService, never()).record(
                any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void updateBranch_shouldKeepExistingStatusWhenRequestStatusIsNull() {

        Long organizationId = 9L;
        Long branchId = 6L;

        Branch existingBranch = new Branch();
        ReflectionTestUtils.setField(existingBranch, "id", branchId);

        existingBranch.setName("Nashik Main Branch");
        existingBranch.setCode("NASHIK06");
        existingBranch.setCity("Nashik");
        existingBranch.setState("Maharashtra");
        existingBranch.setPincode("422005");
        existingBranch.setStatus("INACTIVE");

        UpdateBranchRequest request = new UpdateBranchRequest();
        request.setName("Updated Nashik Branch");
        request.setCode("NASHIK06");
        request.setCity("Nashik");
        request.setState("Maharashtra");
        request.setPincode("422005");
        request.setStatus(null);

        when(branchRepository.findByIdAndOrganization_Id(
                branchId, organizationId))
                .thenReturn(Optional.of(existingBranch));

        when(branchRepository.existsByOrganization_IdAndCodeAndIdNot(
                organizationId, "NASHIK06", branchId))
                .thenReturn(false);

        when(branchRepository.save(existingBranch))
                .thenReturn(existingBranch);

        Branch updatedBranch = branchService.updateBranch(
                organizationId, branchId, request);

        assertEquals("Updated Nashik Branch", updatedBranch.getName());
        assertEquals("INACTIVE", updatedBranch.getStatus());

        verify(branchRepository).save(existingBranch);

        verify(auditService).record(
                eq(organizationId),
                eq("BRANCH_UPDATED"),
                eq("BRANCH"),
                eq(branchId),
                any(JsonNode.class),
                any(JsonNode.class),
                isNull());
    }

    @Test
    void getBranch_shouldReturnBranchSuccessfully() {

        Long organizationId = 9L;
        Long branchId = 6L;

        Branch branch = new Branch();
        branch.setName("Nashik Main Branch");
        branch.setCode("NASHIK06");

        when(branchRepository.findByIdAndOrganization_Id(
                branchId, organizationId))
                .thenReturn(Optional.of(branch));

        Branch result = branchService.getBranch(organizationId, branchId);

        assertSame(branch, result);
        assertEquals("Nashik Main Branch", result.getName());
        assertEquals("NASHIK06", result.getCode());

        verify(organizationService)
                .verifyOrganizationAdmin(organizationId);

        verify(branchRepository)
                .findByIdAndOrganization_Id(branchId, organizationId);
    }

    @Test
    void getBranch_shouldThrowExceptionWhenBranchNotFound() {

        Long organizationId = 9L;
        Long branchId = 999L;

        when(branchRepository.findByIdAndOrganization_Id(
                branchId, organizationId))
                .thenReturn(Optional.empty());

        assertThrows(
                OrganizationNotFoundException.class,
                () -> branchService.getBranch(organizationId, branchId));

        verify(organizationService)
                .verifyOrganizationAdmin(organizationId);

        verify(branchRepository)
                .findByIdAndOrganization_Id(branchId, organizationId);
    }

    @Test
    void getBranch_shouldRejectUnauthorizedUser() {

        Long organizationId = 9L;
        Long branchId = 6L;

        doThrow(new OrganizationAccessDeniedException(
                "You do not have access to this organization."))
                .when(organizationService)
                .verifyOrganizationAdmin(organizationId);

        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> branchService.getBranch(organizationId, branchId));

        verify(branchRepository, never())
                .findByIdAndOrganization_Id(branchId, organizationId);
    }

    @Test
    void getBranches_shouldReturnBranchesForOrganization() {

        Long organizationId = 9L;

        List<Branch> branches = List.of(
                new Branch(),
                new Branch());

        when(branchRepository.findAllByOrganization_Id(organizationId))
                .thenReturn(branches);

        List<Branch> result = branchService.getBranches(organizationId);

        assertEquals(2, result.size());
        assertSame(branches, result);

        verify(organizationService)
                .verifyOrganizationAdmin(organizationId);

        verify(branchRepository)
                .findAllByOrganization_Id(organizationId);
    }

    @Test
    void getBranches_shouldRejectUnauthorizedUser() {

        Long organizationId = 9L;

        doThrow(new OrganizationAccessDeniedException(
                "You do not have access to this organization."))
                .when(organizationService)
                .verifyOrganizationAdmin(organizationId);

        assertThrows(
                OrganizationAccessDeniedException.class,
                () -> branchService.getBranches(organizationId));

        verify(branchRepository, never())
                .findAllByOrganization_Id(organizationId);
    }

    @Test
    void getBranches_shouldReturnEmptyListWhenNoBranchesExist() {

        Long organizationId = 9L;

        when(branchRepository.findAllByOrganization_Id(organizationId))
                .thenReturn(List.of());

        List<Branch> result = branchService.getBranches(organizationId);

        assertEquals(0, result.size());

        verify(organizationService)
                .verifyOrganizationAdmin(organizationId);

        verify(branchRepository)
                .findAllByOrganization_Id(organizationId);
    }
}
