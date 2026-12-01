package ch.admin.bazg.prezius.audit;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.core.env.Environment;
import org.springframework.core.Ordered;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@SpringBootApplication
@EntityScan(basePackages = "ch.admin.bazg.prezius.audit")
@EnableJpaRepositories(basePackages = "ch.admin.bazg.prezius.audit")
@EnableRetry
@EnableTransactionManagement(order = Ordered.LOWEST_PRECEDENCE - 1)
@Slf4j
public class Application {

    public static void main(final String[] args) {

        final Environment env = SpringApplication.run(Application.class, args).getEnvironment();

        log.info("""
            ----------------------------------------------------------
            \t\
            {} is running! &#9825;\s
            \t\
            
            \tFrontend (npm): \t\thttp://localhost:4265
            \tFrontend (bundled): \thttp://localhost:{}{}
            \tSwaggerUI: \t\t\t\thttp://localhost:{}{}/swagger-ui.html?urls.primaryName=UI%20API
            \t\
            Profile(s): \t\t\t{}\
            
            ----------------------------------------------------------""",
            env.getProperty("spring.application.name"),
            env.getProperty("server.servlet.context-path"),
            env.getProperty("server.port"),
            env.getProperty("server.servlet.context-path"),
            env.getProperty("server.port"),
            env.getProperty("server.servlet.context-path"),
            env.getActiveProfiles());
    }
}