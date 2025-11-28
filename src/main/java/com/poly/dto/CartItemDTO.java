package com.poly.dto;

import java.math.BigDecimal;
import lombok.Data;

@Data
public class CartItemDTO {
    private Integer cartItemId;
    private Integer listingId;
    private String itemName;
    private String itemImageUrl;
    private BigDecimal price; 
    private Integer quantity; 
    private Integer stockAvailable; 
    private BigDecimal totalPrice; 
    private String sellerName;
}