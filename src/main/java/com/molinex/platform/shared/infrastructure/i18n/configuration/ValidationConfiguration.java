package com.molinex.platform.shared.infrastructure.i18n.configuration;

import java.util.ResourceBundle;
import org.hibernate.validator.messageinterpolation.ResourceBundleMessageInterpolator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.validation.beanvalidation.LocaleContextMessageInterpolator;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Uses the request locale and the English base bundle, independently of the host OS locale. */
@Configuration
public class ValidationConfiguration implements WebMvcConfigurer {
    @Bean
    @Override
    public LocalValidatorFactoryBean getValidator() {
        var validator = new LocalValidatorFactoryBean();
        var bundles = new ResourceBundleMessageInterpolator(locale -> ResourceBundle.getBundle(
                "ValidationMessages", locale,
                ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES)));
        validator.setMessageInterpolator(new LocaleContextMessageInterpolator(bundles));
        return validator;
    }
}

