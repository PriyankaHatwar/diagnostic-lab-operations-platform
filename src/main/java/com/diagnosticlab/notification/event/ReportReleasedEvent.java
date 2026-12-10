
package com.diagnosticlab.notification.event;

public record ReportReleasedEvent(
        Long organizationId,
        Long reportId,
        Long orderId
) {
}
