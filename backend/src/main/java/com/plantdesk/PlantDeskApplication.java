package com.plantdesk;

import com.plantdesk.startup.WakingPage;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableScheduling;

// UserDetailsServiceAutoConfiguration is excluded because authentication is done by
// AuthService against a SECURITY DEFINER lookup, not by an in-memory user store.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
@EnableScheduling
@EnableCaching
public class PlantDeskApplication {

    public static void main(String[] args) {
        WakingPage.startIfEnabled(System.getenv());
        try {
            SpringApplication.run(PlantDeskApplication.class, args);
        } catch (RuntimeException e) {
            // Its threads would otherwise keep a failed process alive, and the host would never restart it.
            WakingPage.stop();
            throw e;
        }
    }
}
