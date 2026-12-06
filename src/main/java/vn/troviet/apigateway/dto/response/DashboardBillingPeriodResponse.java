package vn.troviet.apigateway.dto.response;

public record DashboardBillingPeriodResponse(int month, int year, long billCount, String totalVnd) {
}
