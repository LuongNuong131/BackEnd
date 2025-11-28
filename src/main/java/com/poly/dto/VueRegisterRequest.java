package com.poly.dto;

import lombok.Data;

@Data
public class VueRegisterRequest {
    private String full_name;
    private String username;
    private String email;
    private String password;
    private String confirm;
}