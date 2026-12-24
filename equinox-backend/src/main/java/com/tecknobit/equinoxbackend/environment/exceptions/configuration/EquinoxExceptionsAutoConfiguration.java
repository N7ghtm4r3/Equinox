package com.tecknobit.equinoxbackend.environment.exceptions.configuration;

import com.tecknobit.equinoxbackend.environment.exceptions.EquinoxGlobalExceptionHandler;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/**
 * The {@code EquinoxExceptionsAutoConfiguration} class is useful to provide the default handler that converts
 * validation failures and Equinox exceptions into HTTP responses
 *
 * <p>Spring Boot loads this class through its auto-configuration imports, so applications do not
 * need to import it or include it in component scanning
 *
 * @author N7ghtm4r3 - Tecknobit
 *
 * @since 2.0.0
 */
@AutoConfiguration
public class EquinoxExceptionsAutoConfiguration {

    /**
     * Method used to provide the default exception handler when the application has not registered a compatible bean
     *
     * <p>A bean of a subclass also replaces this default. A handler already registered through component
     * scanning or an explicit import is retained without creating a second one
     *
     * @return the default exception handler as {@link EquinoxGlobalExceptionHandler}
     */
    @Bean
    @ConditionalOnMissingBean(EquinoxGlobalExceptionHandler.class)
    public EquinoxGlobalExceptionHandler equinoxGlobalExceptionHandler() {
        return new EquinoxGlobalExceptionHandler();
    }

}