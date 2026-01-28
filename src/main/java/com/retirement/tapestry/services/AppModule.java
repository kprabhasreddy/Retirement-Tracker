package com.retirement.tapestry.services;

import org.apache.tapestry5.SymbolConstants;
import org.apache.tapestry5.commons.MappedConfiguration;
import org.apache.tapestry5.commons.OrderedConfiguration;
import org.apache.tapestry5.http.services.Request;
import org.apache.tapestry5.http.services.RequestFilter;
import org.apache.tapestry5.http.services.RequestHandler;
import org.apache.tapestry5.http.services.Response;
import org.apache.tapestry5.ioc.ServiceBinder;
import org.apache.tapestry5.ioc.annotations.Contribute;
import org.apache.tapestry5.ioc.annotations.ImportModule;
import org.apache.tapestry5.ioc.annotations.Local;
import org.apache.tapestry5.services.ComponentClassResolver;
import org.apache.tapestry5.services.LibraryMapping;
import org.slf4j.Logger;

import java.io.IOException;

/**
 * Tapestry IoC module for application configuration.
 * Integrates Tapestry with Spring services.
 */
public class AppModule {

    /**
     * Bind service interfaces to implementations.
     */
    public static void bind(ServiceBinder binder) {
        // Bind custom Tapestry services here if needed
    }

    /**
     * Configure application symbols.
     */
    public static void contributeApplicationDefaults(MappedConfiguration<String, Object> configuration) {
        // Application version for cache busting
        configuration.add(SymbolConstants.APPLICATION_VERSION, "1.0.0-SNAPSHOT");

        // Development mode - set to false in production
        configuration.add(SymbolConstants.PRODUCTION_MODE, false);

        // Enable GZIP compression
        configuration.add(SymbolConstants.GZIP_COMPRESSION_ENABLED, true);

        // Charset
        configuration.add(SymbolConstants.CHARSET, "UTF-8");

        // HMAC passphrase for security
        configuration.add(SymbolConstants.HMAC_PASSPHRASE, "retirement-tracker-hmac-secret-key");

        // Supported locales
        configuration.add(SymbolConstants.SUPPORTED_LOCALES, "en");
    }

    /**
     * Configure component libraries.
     */
    @Contribute(ComponentClassResolver.class)
    public static void contributeComponentClassResolver(
            MappedConfiguration<String, LibraryMapping> configuration) {
        // Add custom library mappings if needed
        configuration.add("retirement", new LibraryMapping("retirement", "com.retirement.tapestry"));
    }

    /**
     * Add request filter for timing/logging.
     */
    public RequestFilter buildTimingFilter(final Logger log) {
        return new RequestFilter() {
            public boolean service(Request request, Response response, RequestHandler handler)
                    throws IOException {
                long startTime = System.currentTimeMillis();

                try {
                    return handler.service(request, response);
                } finally {
                    long elapsed = System.currentTimeMillis() - startTime;
                    log.debug("Request time: {} ms - {}", elapsed, request.getPath());
                }
            }
        };
    }

    /**
     * Configure request handler with timing filter.
     */
    public void contributeRequestHandler(OrderedConfiguration<RequestFilter> configuration,
                                         @Local RequestFilter filter) {
        configuration.add("Timing", filter);
    }
}
