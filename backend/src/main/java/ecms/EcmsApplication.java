package ecms;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(
    exclude =
        org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration
            .class)
public class EcmsApplication {
  public static void main(String[] args) {
    SpringApplication.run(EcmsApplication.class, args);
  }
}
