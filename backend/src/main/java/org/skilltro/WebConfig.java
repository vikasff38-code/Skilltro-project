package org.skilltro;

import java.util.Arrays;
import java.util.List;
import java.net.URI;
import org.springframework.core.env.Environment;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
class WebConfig implements WebMvcConfigurer {
  private final List<String> allowedOrigins;
  WebConfig(@Value("${skilltro.cors.allowed-origins:}") String origins,Environment environment){
    this.allowedOrigins=Arrays.stream(origins.split(",")).map(String::trim).filter(s->!s.isEmpty()).toList();
    if(Arrays.asList(environment.getActiveProfiles()).contains("production")
        &&(allowedOrigins.size()!=1||!isHttpsOrigin(allowedOrigins.get(0)))){
      throw new IllegalStateException("Production requires exactly one HTTPS origin in SKILLTRO_CORS_ALLOWED_ORIGINS");
    }
  }
  private static boolean isHttpsOrigin(String value){
    try{URI origin=URI.create(value);return "https".equalsIgnoreCase(origin.getScheme())&&origin.getHost()!=null&&origin.getRawPath().isEmpty()&&origin.getRawQuery()==null&&origin.getRawFragment()==null;}
    catch(IllegalArgumentException exception){return false;}
  }
  @Override public void addCorsMappings(CorsRegistry registry){
    registry.addMapping("/api/**").allowedOrigins(allowedOrigins.toArray(String[]::new))
        .allowedMethods("GET","POST","PUT","DELETE","OPTIONS")
        .allowedHeaders("Content-Type","Accept","X-CSRF-Token")
        .allowCredentials(true).maxAge(3600);
  }
}
