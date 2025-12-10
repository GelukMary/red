package com.example.red.Utils;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.Claims;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Date;
import java.util.concurrent.TimeUnit;

import static com.example.red.Utils.MyConstants.TOKEN_CACHE_TTL;
import static com.example.red.Utils.MyConstants.TOKEN_KEY;

@Component
public class JwtUtil {
    private static final String secretKey = "RedProjectConfigForJwtKey"; // 替换为你的密钥

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    private static StringRedisTemplate stringRedisTemplate1;

    @PostConstruct
    public void init() {
        stringRedisTemplate1 = stringRedisTemplate;
    }

    // 生成 JWT 令牌
    public static String generateToken(String username) {
        return "Bearer"+Jwts.builder()
                .setSubject(username)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 1000 * 60 * 60 * 24)) // 设置过期时间为 1 天
                .signWith(SignatureAlgorithm.HS256, secretKey)
                .compact();
    }

    // 解析 JWT 令牌
    public static Claims extractClaims(String token) {
        return Jwts.parser()
                .setSigningKey(secretKey)
                .parseClaimsJws(token)
                .getBody();
    }

    // 获取用户名
    public static String extractUsername(String token) {
        return extractClaims(token).getSubject();
    }

    // 抛去开头的获取用户名
    public static String getUsername(String token){
        token = token.substring(6);
        return extractUsername(token);
    }

    // 检查令牌是否已过期
    public static boolean isTokenExpired(String token) {
        return extractClaims(token).getExpiration().before(new Date());
    }

    // 检查令牌是否将要过期
    public static boolean isTokenWillExpired(String token){
        return extractClaims(token).getExpiration().before(new Date(System.currentTimeMillis()+3 * 60 * 60 * 1000));
    }

    // 验证 JWT 令牌
    public static boolean validateToken(String token, String username) {
        return (username.equals(extractUsername(token)) && !isTokenExpired(token));
    }

    public static String getTokenFromCookie(HttpServletRequest request){
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if ("token".equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }
        return null;
    }

    public static void setTokenToCookieAndCache(HttpServletResponse response, String token, String username) {
        Cookie cookie = new Cookie("token", token);
        cookie.setPath("/");       // 适用于整个应用
        cookie.setMaxAge(1000 * 60 * 60 * 24);    // 1天有效期
        response.addCookie(cookie);
        stringRedisTemplate1.opsForValue().set(TOKEN_KEY + username,token, TOKEN_CACHE_TTL, TimeUnit.HOURS);
    }

    public static boolean checkUserSignalLogin(String token){
        String telephone = extractUsername(token);
        String login_token = stringRedisTemplate1.opsForValue().get(TOKEN_KEY + telephone);
        if(login_token == null || !login_token.startsWith("Bearer"))
            return true;
        login_token = login_token.substring(6);
        return !token.equals(login_token);
    }
}

