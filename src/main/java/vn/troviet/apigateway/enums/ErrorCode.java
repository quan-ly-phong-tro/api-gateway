package vn.troviet.apigateway.enums;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    DASHBOARD_UPSTREAM_UNAVAILABLE(HttpStatus.BAD_GATEWAY, "Chưa tải được dữ liệu từ các dịch vụ của Tổng quan. Vui lòng thử lại.");

    private final HttpStatus status;
    private final String message;

    ErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    public HttpStatus status() {
        return status;
    }

    public String message() {
        return message;
    }
}
