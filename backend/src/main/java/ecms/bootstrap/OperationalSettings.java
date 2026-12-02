package ecms.bootstrap;

import java.time.Duration;
import java.time.Instant;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("ecms")
public record OperationalSettings(
    Instant fixedDemoTime,
    @DefaultValue("60s") Duration loginWindow,
    @DefaultValue("120") int globalLoginLimit,
    @DefaultValue("8") int accountLoginLimit) {
  public OperationalSettings {
    if (loginWindow.isNegative()
        || loginWindow.isZero()
        || accountLoginLimit < 1
        || globalLoginLimit < accountLoginLimit)
      throw new IllegalArgumentException(
          "Configure a positive ECMS login window and valid account/global limits.");
  }
}
