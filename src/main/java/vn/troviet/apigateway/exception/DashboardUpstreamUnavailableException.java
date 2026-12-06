package vn.troviet.apigateway.exception;

import vn.troviet.apigateway.enums.ErrorCode;

public class DashboardUpstreamUnavailableException extends BusinessException {

    public DashboardUpstreamUnavailableException(Throwable cause) {
        super(ErrorCode.DASHBOARD_UPSTREAM_UNAVAILABLE, cause);
    }
}
