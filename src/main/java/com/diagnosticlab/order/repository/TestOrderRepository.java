
package com.diagnosticlab.order.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.diagnosticlab.order.domain.TestOrder;

public interface TestOrderRepository extends JpaRepository<TestOrder, Long> {

    Optional<TestOrder> findByIdAndOrganizationId(
            Long orderId,
            Long organizationId
    );

    List<TestOrder> findAllByOrganizationId(Long organizationId);

    boolean existsByOrganizationIdAndOrderNumber(
            Long organizationId,
            String orderNumber
    );
}
