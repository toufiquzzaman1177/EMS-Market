package com.ecommerce.app.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import java.util.List;

@Data
@AllArgsConstructor
public class JwtResponse {
    private String token;
    private Long userId;
    private String email;
    private String firstName;
    private String lastName;
    private List<String> roles;
}
