package com.wzu.labreserve.security;

import com.wzu.labreserve.entity.User;
import com.wzu.labreserve.repository.UserRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * JWT 认证过滤器：
 * 1. 解析 Authorization: Bearer xxx；
 * 2. 从数据库实时加载用户、角色、权限（因此角色权限修改后立即生效）；
 * 3. 校验用户是否被禁用、Token 版本号是否与数据库一致（退出登录后旧 Token 返回 401）。
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(JwtUtil jwtUtil, UserRepository userRepository) {
        this.jwtUtil = jwtUtil;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7).trim();
            try {
                Claims claims = jwtUtil.parseToken(token);
                Long userId = Long.valueOf(claims.getSubject());
                Integer tokenVersion = claims.get("tv", Integer.class);
                Optional<User> optional = userRepository.findWithRolesById(userId);
                if (optional.isPresent()) {
                    User user = optional.get();
                    boolean enabled = user.getStatus() != null && user.getStatus() == 1;
                    boolean versionMatch = tokenVersion != null && tokenVersion.equals(user.getTokenVersion());
                    if (enabled && versionMatch) {
                        Set<GrantedAuthority> authorities = new HashSet<>();
                        user.getRoles().forEach(role -> {
                            authorities.add(new SimpleGrantedAuthority("ROLE_" + role.getCode()));
                            role.getPermissions().forEach(p -> authorities.add(new SimpleGrantedAuthority(p.getCode())));
                        });
                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(user.getUsername(), null, authorities);
                        authentication.setDetails(user.getId());
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    }
                }
            } catch (JwtException | IllegalArgumentException e) {
                // Token 非法或过期：不设置认证信息，受保护接口将由 EntryPoint 返回 401
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    }
}
