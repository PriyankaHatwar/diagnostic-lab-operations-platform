
package com.diagnosticlab.reporting.repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.diagnosticlab.order.domain.TestOrder;
import com.diagnosticlab.sample.domain.Sample;
import com.diagnosticlab.report.domain.Report;

public interface ReportingRepository extends JpaRepository<TestOrder, Long> {

	// Total orders
	@Query("""
			SELECT COUNT(o)
			FROM TestOrder o
			WHERE o.organizationId = :organizationId
			AND (:startDate IS NULL OR o.orderDate >= :startDate)
			AND (:endDate IS NULL OR o.orderDate <= :endDate)
			""")
	Long countOrders(@Param("organizationId") Long organizationId, @Param("startDate") LocalDateTime startDate,
			@Param("endDate") LocalDateTime endDate);

	// Total revenue
	@Query("""
			SELECT COALESCE(SUM(o.totalAmount), 0)
			FROM TestOrder o
			WHERE o.organizationId = :organizationId
			AND (:startDate IS NULL OR o.orderDate >= :startDate)
			AND (:endDate IS NULL OR o.orderDate <= :endDate)
			""")
	BigDecimal calculateTotalRevenue(@Param("organizationId") Long organizationId,
			@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

	// Order count by status
	@Query("""
			SELECT o.status, COUNT(o)
			FROM TestOrder o
			WHERE o.organizationId = :organizationId
			AND (:startDate IS NULL OR o.orderDate >= :startDate)
			AND (:endDate IS NULL OR o.orderDate <= :endDate)
			GROUP BY o.status
			ORDER BY o.status
			""")
	List<Object[]> getOrderStatusCounts(@Param("organizationId") Long organizationId,
			@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

	// Total samples
	@Query("""
			SELECT COUNT(s)
			FROM Sample s
			WHERE s.organizationId = :organizationId
			AND (:startDate IS NULL OR s.collectedAt >= :startDate)
			AND (:endDate IS NULL OR s.collectedAt <= :endDate)
			""")
	Long countSamples(@Param("organizationId") Long organizationId, @Param("startDate") LocalDateTime startDate,
			@Param("endDate") LocalDateTime endDate);

	// Sample count by status
	@Query("""
			SELECT s.status, COUNT(s)
			FROM Sample s
			WHERE s.organizationId = :organizationId
			AND (:startDate IS NULL OR s.collectedAt >= :startDate)
			AND (:endDate IS NULL OR s.collectedAt <= :endDate)
			GROUP BY s.status
			ORDER BY s.status
			""")
	List<Object[]> getSampleStatusCounts(@Param("organizationId") Long organizationId,
			@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

	// Total released reports
	@Query("""
			SELECT COUNT(r)
			FROM Report r
			WHERE r.organizationId = :organizationId
			AND r.status = 'RELEASED'
			AND r.releasedAt IS NOT NULL
			AND (:startDate IS NULL OR r.releasedAt >= :startDate)
			AND (:endDate IS NULL OR r.releasedAt <= :endDate)
			""")
	Long countReleasedReports(@Param("organizationId") Long organizationId, @Param("startDate") LocalDateTime startDate,
			@Param("endDate") LocalDateTime endDate);

	// Report count by status
	@Query("""
			SELECT r.status, COUNT(r)
			FROM Report r
			WHERE r.organizationId = :organizationId
			AND (:startDate IS NULL OR r.createdAt >= :startDate)
			AND (:endDate IS NULL OR r.createdAt <= :endDate)
			GROUP BY r.status
			ORDER BY r.status
			""")
	List<Object[]> getReportStatusCounts(@Param("organizationId") Long organizationId,
			@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

	// Branch-wise order count and revenue
	@Query("""
			SELECT b.id, b.name, COUNT(o), COALESCE(SUM(o.totalAmount), 0)
			FROM TestOrder o,
			     com.diagnosticlab.iam.domain.Branch b
			WHERE o.organizationId = :organizationId
			AND b.id = o.branchId
			AND b.organization.id = :organizationId
			AND (:startDate IS NULL OR o.orderDate >= :startDate)
			AND (:endDate IS NULL OR o.orderDate <= :endDate)
			GROUP BY b.id, b.name
			ORDER BY b.name
			""")
	List<Object[]> getBranchOrderAnalytics(@Param("organizationId") Long organizationId,
			@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

	// Branch-wise sample count
	@Query("""
			SELECT b.id, b.name, COUNT(s)
			FROM Sample s,
			     com.diagnosticlab.iam.domain.Branch b
			WHERE s.organizationId = :organizationId
			AND b.id = (
			    SELECT o.branchId
			    FROM TestOrder o
			    WHERE o.id = s.orderId
			    AND o.organizationId = :organizationId
			)
			AND b.organization.id = :organizationId
			AND (:startDate IS NULL OR s.collectedAt >= :startDate)
			AND (:endDate IS NULL OR s.collectedAt <= :endDate)
			GROUP BY b.id, b.name
			ORDER BY b.name
			""")
	List<Object[]> getBranchSampleAnalytics(@Param("organizationId") Long organizationId,
			@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);
}
