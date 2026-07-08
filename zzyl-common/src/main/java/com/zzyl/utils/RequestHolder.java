package com.zzyl.utils;

import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;


public class RequestHolder {

    public static Long getCurrentUserId() {
        //从请求头中获取令牌（会员id）
        ServletRequestAttributes requestAttributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = requestAttributes.getRequest();
        String token = request.getHeader("Authorization");
        Claims map = JwtUtil.parseJWT(token);
        Long userId = map.get("id", Long.class);
        return userId;
    }
}
