package com.poly.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminSummaryDTO {
    private long totalUsers;
    private long totalItems; // Tổng số item gốc (trong bảng item)
    private long activeListings; // Số listing đang 'Active'
    private double totalPlayerGold; // Tổng vàng của tất cả người chơi
}