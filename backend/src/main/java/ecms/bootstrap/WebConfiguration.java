package ecms.bootstrap;

import ecms.infrastructure.web.ContractParameters;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.*;

@Configuration
public class WebConfiguration implements WebMvcConfigurer {
  private final ContractParameters parameters;

  public WebConfiguration(ContractParameters p) {
    parameters = p;
  }

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry.addInterceptor(parameters).addPathPatterns("/api/v1/**");
  }
}
