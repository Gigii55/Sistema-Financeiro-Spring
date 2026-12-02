package com.ifpr.backend.config;

import java.util.List;
import java.util.stream.Stream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfig implements WebMvcConfigurer {

  @Value("${app.frontend.url:http://localhost:5173}")
  private String frontendUrl;

  @Value("${app.cors.additional-origins:}")
  private List<String> origensAdicionais;

  @Override
  public void addCorsMappings(CorsRegistry registry) {

    String[] origens = Stream.concat(Stream.of(frontendUrl), origensAdicionais.stream())
      .map(String::trim)
      .filter(origem -> !origem.isEmpty())
      .distinct()
      .toArray(String[]::new);

    registry.addMapping("/**")
      .allowedOrigins(origens)
      .allowedMethods("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS")
      .allowedHeaders("*")
      .allowCredentials(true)
      .maxAge(3600);
  }
}