package ch.admin.bazg.prezius.audit.config;

import ch.admin.bazg.prezius.audit.Application;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationPropertiesScan(basePackageClasses = Application.class)
class PropertiesScanConfig {
}
