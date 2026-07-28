package com.example.security;


import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.Map;


@Component // 交给 Spring 管理
public class JwtUtil {

    private SecretKey key;
    private long expirationTime;
    private long refreshExpirationTime;

    // 从配置文件读取密钥和过期时间
    public JwtUtil(@Value("${jwt.secret}") String secret,
                   @Value("${jwt.expiration}") long expirationTime,
                   @Value("${jwt.refresh-expiration}") long refreshExpirationTime){
        this.key = Keys.hmacShaKeyFor ( secret.getBytes() );
        this.expirationTime = expirationTime;
        this.refreshExpirationTime = refreshExpirationTime;
    }

    /**
     * 生成 Access Token
     */
    public String generateToken(String username, Integer role) {
        return Jwts.builder()
                .claims ( Map.of("username", username,"role", role)) // 存入负载信息
                .issuedAt ( new Date() )                    // 签发时间
                .expiration ( new Date (System.currentTimeMillis() + expirationTime) )  // 过期时间
                .signWith ( key )                               // 签名
                .compact();
    }

    /**
     * 生成 Refresh Token（有效期更长，仅用于刷新 access token）
     */
    public String generateRefreshToken(String username, Integer role) {
        return Jwts.builder()
                .claims(Map.of("username", username, "role", role, "type", "refresh"))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + refreshExpirationTime))
                .signWith(key)
                .compact();
    }

    /**
     * 从 Token 中解析用户名
     * @param token JWT 令牌
     * @return 用户名
     */

    public String extractUsername(String token){
        return Jwts.parser()
                .verifyWith ( key )     // 使用同样的密钥严重
                .build ()
                .parseSignedClaims ( token ) // 解析并验证签名
                .getPayload ()
                .get ("username", String.class);    //获取负载中的用户名
    }

    public Integer extractRole(String token){
        return Jwts.parser()
                .verifyWith ( key )
                .build ()
                .parseSignedClaims ( token )
                .getPayload ()
                .get ("role", Integer.class);
    }

    /**
     * 从 Token 中解析签发时间（用于判断是否在密码修改之前签发）
     */
    public Date extractIssuedAt(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getIssuedAt();
    }

    /**
     * 获取 token 剩余有效时间（毫秒），负数表示已过期
     */
    public long getRemainingExpiration(String token) {
        try {
            Date expiration = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload()
                    .getExpiration();
            return expiration.getTime() - System.currentTimeMillis();
        } catch (io.jsonwebtoken.ExpiredJwtException e) {
            // Token 已过期，从异常中提取过期时间
            return e.getClaims().getExpiration().getTime() - System.currentTimeMillis();
        }
    }

}
