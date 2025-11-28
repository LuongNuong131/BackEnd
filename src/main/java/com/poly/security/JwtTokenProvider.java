package com.poly.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.stream.Collectors;

@Component
public class JwtTokenProvider {

    private static final Logger logger = LoggerFactory.getLogger(JwtTokenProvider.class);

    // Key bí mật CỐ ĐỊNH (cần đủ dài, nên dùng Base64 và lấy từ file properties trong môi trường thực tế)
    private final String JWT_SECRET_STRING = "DayLaMotChuoiBiMatRatDaiCuaLuongNuongDeMaHoaJWTTokenChoDuAnEchoMMO";
    
    // Tạo key từ chuỗi bí mật
    private final SecretKey jwtSecret = Keys.hmacShaKeyFor(JWT_SECRET_STRING.getBytes(StandardCharsets.UTF_8));

    // 24 giờ
    private final long jwtExpirationMs = 86400000; 

    /**
     * @description Tạo Token JWT khi đăng nhập.
     */
    public String generateToken(Authentication authentication) {
        CustomUserDetails userPrincipal = (CustomUserDetails) authentication.getPrincipal();

        String roles = userPrincipal.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.joining(","));

        return Jwts.builder()
                .setSubject(userPrincipal.getUsername())
                .claim("authorities", roles)
                .setIssuedAt(new Date())
                .setExpiration(new Date(new Date().getTime() + jwtExpirationMs))
                .signWith(jwtSecret)
                .compact();
    }

    /**
     * @description Lấy username (subject) từ Token JWT.
     */
    public String getUsernameFromJwt(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(jwtSecret)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        
        return claims.getSubject();
    }

    /**
     * @description Xác thực Token JWT và kiểm tra username khớp với UserDetails.
     */
    public boolean validateToken(String token, UserDetails userDetails) {
        try {
            final String username = getUsernameFromJwt(token);
            
            // Xác thực chữ ký token (Ném ngoại lệ nếu hết hạn/sai)
            Jwts.parser()
                .verifyWith(jwtSecret)
                .build()
                .parseSignedClaims(token);

            // Kiểm tra Username có khớp không
            return username.equals(userDetails.getUsername());
        } catch (Exception e) {
            logger.error("Validate JWT thất bại: {}", e.getMessage());
        }
        return false;
    }
}