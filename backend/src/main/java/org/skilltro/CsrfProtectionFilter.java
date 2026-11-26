package org.skilltro;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Protects cookie-authenticated API writes with a synchronizer token bound to the session. */
@Component
class CsrfProtectionFilter extends OncePerRequestFilter {
  private static final Set<String> SAFE_METHODS=Set.of("GET","HEAD","OPTIONS","TRACE");
  private final Set<String> allowedOrigins;

  CsrfProtectionFilter(@Value("${skilltro.cors.allowed-origins:}") String origins){
    this.allowedOrigins=Arrays.stream(origins.split(",")).map(String::trim).filter(s->!s.isEmpty()).collect(Collectors.toUnmodifiableSet());
  }

  @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)
      throws ServletException,IOException {
    String path=request.getRequestURI().substring(request.getContextPath().length());
    if(!path.startsWith("/api/")||SAFE_METHODS.contains(request.getMethod())){chain.doFilter(request,response);return;}

    String origin=request.getHeader("Origin");
    if(origin!=null&&!allowedOrigins.contains(origin)){reject(response,"This origin is not allowed.");return;}

    HttpSession session=request.getSession(false);
    Object expected=session==null?null:session.getAttribute(Api.CSRF_SESSION_KEY);
    String received=request.getHeader("X-CSRF-Token");
    if(!(expected instanceof String token)||received==null
        ||!MessageDigest.isEqual(token.getBytes(StandardCharsets.UTF_8),received.getBytes(StandardCharsets.UTF_8))){
      reject(response,"The request security token is missing or expired. Refresh the page and try again.");return;
    }
    chain.doFilter(request,response);
  }

  private static void reject(HttpServletResponse response,String message)throws IOException{
    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
    response.getWriter().write("{\"message\":\""+message+"\"}");
  }
}
