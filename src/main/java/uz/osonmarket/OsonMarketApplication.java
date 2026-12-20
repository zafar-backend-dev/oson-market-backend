package uz.osonmarket;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class OsonMarketApplication {
    public static void main(String[] args) {
        var application = new SpringApplication(OsonMarketApplication.class);
        if (LocalIdeStartup.launchedFromIdea()) {
            application.setHeadless(false);
            application.setDefaultProperties(java.util.Map.of(
                    "spring.profiles.default", "local-test", "spring.main.headless", "false"));
        }
        application.addInitializers(new LocalIdeStartup());
        application.run(args);
    }
}
