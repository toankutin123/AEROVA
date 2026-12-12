package com.airline.config.security;

import com.airline.dto.auth.AuthDtos.SessionUser;
import com.airline.repository.account.AccountRepository;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.*;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * LỚP CẤU HÌNH: SecurityConfig.
 *
 * <p>Cấu hình Spring Security: phân quyền URL, phiên đăng nhập, CSRF, CORS, mật khẩu và xử lý đăng xuất.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> Spring quản lý cấu hình này; các annotation quyết định khi nào bean hoặc tác vụ nền được bật.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Configuration
public class SecurityConfig {

  @Bean
  PasswordEncoder passwordEncoder() {
    return Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();
  }

  @Bean
  SecurityContextRepository contextRepository() {
    return new HttpSessionSecurityContextRepository();
  }

  @Bean
  SecurityFilterChain security(
    HttpSecurity http,
    SecurityContextRepository repository,
    AccountRepository accounts
  ) throws Exception {
    http
      .authorizeHttpRequests(a ->
        a
          .requestMatchers(
            "/api/holidays",
            "/api/holidays/*",
            "/api/flights/popular-routes",
            "/api/flights/route-reviews",
            "/api/auth/csrf",
            "/api/auth/login",
            "/api/auth/register",
            "/api/auth/forgot-password",
            "/api/auth/reset-password",
            "/error"
          )
          .permitAll()
          .requestMatchers("/api/admin/**")
          .hasRole("ADMIN")
          .requestMatchers("/api/**")
          .authenticated()
          .anyRequest()
          .permitAll()
      )
      .securityContext(c -> c.securityContextRepository(repository))
      .requestCache(AbstractHttpConfigurer::disable)
      .formLogin(AbstractHttpConfigurer::disable)
      .httpBasic(AbstractHttpConfigurer::disable)
      .exceptionHandling(e ->
        e
          .authenticationEntryPoint((req, res, ex) ->
            json(res, 401, "Vui lòng đăng nhập để tiếp tục.")
          )
          .accessDeniedHandler((req, res, ex) ->
            json(
              res,
              403,
              "Bạn không có quyền thực hiện thao tác này hoặc phiên xác thực đã thay đổi."
            )
          )
      )
      .logout(l ->
        l
          .logoutUrl("/api/auth/logout")
          .deleteCookies("JSESSIONID")
          .logoutSuccessHandler((req, res, auth) -> res.setStatus(204))
      )
      .addFilterAfter(
        new SessionVersionFilter(accounts),
        SecurityContextHolderFilter.class
      );
    // CSRF remains enabled; GET /api/auth/csrf gives the SPA its masked token.
    return http.build();
  }

  static void json(HttpServletResponse res, int status, String message)
    throws IOException {
    res.setStatus(status);
    res.setContentType("application/json;charset=UTF-8");
    res.getWriter().write("{\"message\":\"" + message + "\"}");
  }

  static final class SessionVersionFilter extends OncePerRequestFilter {

    private final AccountRepository accounts;

    SessionVersionFilter(AccountRepository a) {
      accounts = a;
    }

    @Override
    protected void doFilterInternal(
      HttpServletRequest req,
      HttpServletResponse res,
      FilterChain chain
    ) throws ServletException, IOException {
      var auth = SecurityContextHolder.getContext().getAuthentication();
      if (auth != null && auth.getPrincipal() instanceof SessionUser user) {
        boolean current = accounts
          .byId(user.id())
          .map(a -> a.enabled() && a.sessionVersion() == user.version())
          .orElse(false);
        if (!current) {
          var s = req.getSession(false);
          if (s != null) s.invalidate();
          SecurityContextHolder.clearContext();
        }
      }
      chain.doFilter(req, res);
    }
  }
}
