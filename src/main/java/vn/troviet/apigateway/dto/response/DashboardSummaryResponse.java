package vn.troviet.apigateway.dto.response;

import java.util.List;

public record DashboardSummaryResponse(
        int totalRooms,
        long roomsWithStartedContracts,
        int totalContracts,
        DashboardBillingPeriodResponse currentPeriod,
        List<DashboardBillingPeriodResponse> billingHistory
) {
}
