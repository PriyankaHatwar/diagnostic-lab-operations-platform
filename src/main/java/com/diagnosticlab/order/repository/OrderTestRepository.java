
package com.diagnosticlab.order.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.diagnosticlab.order.domain.OrderTest;

public interface OrderTestRepository extends JpaRepository<OrderTest, Long> {

    List<OrderTest> findAllByOrderIdAndOrganizationId(
            Long orderId,
            Long organizationId
    );

    boolean existsByOrderIdAndTestId(Long orderId, Long testId);

    Optional<OrderTest> findByIdAndOrderIdAndOrganizationId(
            Long orderTestId,
            Long orderId,
            Long organizationId
    );
}
