package vn.troviet.apigateway.mapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.springframework.stereotype.Component;
import vn.troviet.apigateway.client.DashboardClient;
import vn.troviet.apigateway.dto.response.DashboardBillingPeriodResponse;
import vn.troviet.apigateway.dto.response.DashboardSummaryResponse;

@Component
public class DashboardSummaryMapper {

    public DashboardSummaryResponse toResponse(
            LocalDate today, List<DashboardClient.Room> rooms,
            List<DashboardClient.Contract> contracts, List<DashboardClient.Bill> bills
    ) {
        var roomIds = rooms.stream().map(DashboardClient.Room::id).collect(Collectors.toSet());
        long roomsWithStartedContracts = contracts.stream()
                .filter(contract -> !contract.startsOn().isAfter(today) && roomIds.contains(contract.roomId()))
                .map(DashboardClient.Contract::roomId)
                .distinct()
                .count();

        YearMonth currentMonth = YearMonth.from(today);
        YearMonth firstMonth = currentMonth.minusMonths(5);
        var billsByMonth = bills.stream()
                .filter(bill -> !bill.billingMonth().isBefore(firstMonth) && !bill.billingMonth().isAfter(currentMonth))
                .collect(Collectors.groupingBy(DashboardClient.Bill::billingMonth));
        var billingHistory = IntStream.range(0, 6)
                .mapToObj(firstMonth::plusMonths)
                .map(month -> toPeriod(month, billsByMonth.getOrDefault(month, List.of())))
                .toList();
        return new DashboardSummaryResponse(roomIds.size(), roomsWithStartedContracts, contracts.size(),
                billingHistory.getLast(), billingHistory);
    }

    private DashboardBillingPeriodResponse toPeriod(YearMonth month, List<DashboardClient.Bill> bills) {
        BigDecimal total = bills.stream().map(DashboardClient.Bill::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new DashboardBillingPeriodResponse(month.getMonthValue(), month.getYear(), bills.size(), total.toPlainString());
    }
}
