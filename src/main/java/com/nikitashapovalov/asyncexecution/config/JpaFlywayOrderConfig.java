package com.nikitashapovalov.asyncexecution.config;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.annotation.Configuration;

/**
 * Enforces Flyway migration before Hibernate schema validation.
 */
@Configuration
public class JpaFlywayOrderConfig implements BeanFactoryPostProcessor {
    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) throws BeansException {
        if (!beanFactory.containsBean("flyway")) {
            return;
        }
        String[] emfBeanNames = beanFactory.getBeanNamesForType(jakarta.persistence.EntityManagerFactory.class, true, false);
        for (String emfBeanName : emfBeanNames) {
            var beanDef = beanFactory.getBeanDefinition(emfBeanName);
            beanDef.setDependsOn("flyway");
        }
    }
}
