package com.poly.exception;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor; // <-- Đảm bảo có
import lombok.Data;
import lombok.NoArgsConstructor; // <-- Đảm bảo có

@Data
@AllArgsConstructor // <-- Cần cho việc gọi constructor 4 tham số
@NoArgsConstructor
public class ErrorResponse {
    private int statusCode;
    private String message;
    private LocalDateTime timestamp;
    private String details;
}