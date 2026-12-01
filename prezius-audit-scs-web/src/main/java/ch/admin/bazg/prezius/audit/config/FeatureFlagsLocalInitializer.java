package ch.admin.bazg.prezius.audit.config;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.togglz.core.context.FeatureContext;

import java.util.Arrays;

@Component
@Profile("local")
public class FeatureFlagsLocalInitializer {

    @EventListener(ApplicationReadyEvent.class)
    public void enableAllFeatureFlags() {
        Arrays.stream(FeatureFlags.values()).forEach(featureFlag -> FeatureContext.getFeatureManager().enable(featureFlag));
    }
}
