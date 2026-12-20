package uz.osonmarket.contact.config;

import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.datasource.init.DataSourceInitializer;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.core.io.ClassPathResource;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;

@Configuration
@Profile("local-test")
public class ContactSchemaConfig {

    @Bean
    DataSourceInitializer contactSchemaInitializer(
            DataSource dataSource
    ) {
        ResourceDatabasePopulator populator =
                new ResourceDatabasePopulator(
                        new ClassPathResource(
                            "db/contact/contact_methods.sql"
                        )
                );

        DataSourceInitializer initializer =
                new DataSourceInitializer();

        initializer.setDataSource(dataSource);
        initializer.setDatabasePopulator(populator);

        return initializer;
    }

    @Bean
    static BeanFactoryPostProcessor contactSchemaDependency() {
        return factory -> {
            if (!factory.containsBeanDefinition(
                    "entityManagerFactory")) {
                return;
            }

            var definition = factory.getBeanDefinition(
                    "entityManagerFactory"
            );

            var dependencies =
                    new java.util.LinkedHashSet<String>();

            if (definition.getDependsOn() != null) {
                dependencies.addAll(
                        java.util.Arrays.asList(
                                definition.getDependsOn()
                        )
                );
            }

            dependencies.add("contactSchemaInitializer");

            definition.setDependsOn(
                    dependencies.toArray(String[]::new)
            );
        };
    }
}