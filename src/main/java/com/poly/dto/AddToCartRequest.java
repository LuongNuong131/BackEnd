package com.poly.dto;
import lombok.Data;

@Data
public class AddToCartRequest {
    private Integer listingId;
    private Integer quantity;
}