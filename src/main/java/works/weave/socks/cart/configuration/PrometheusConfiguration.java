package works.weave.socks.cart.configuration;

import io.prometheus.client.exporter.MetricsServlet;
import io.prometheus.client.hotspot.DefaultExports;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Serves Prometheus metrics (the HTTP request histogram from HTTPMonitoringInterceptor plus JVM metrics) at
 * /metrics, as the orders service does. Replaces @EnablePrometheusEndpoint from simpleclient_spring_boot,
 * which only works on Spring Boot 1.x.
 */
@Configuration
public class PrometheusConfiguration {
    @Bean
    public ServletRegistrationBean<MetricsServlet> prometheusMetricsServlet(
            @Value("${prometheus.metrics.path:/metrics}") String metricsPath) {
        DefaultExports.initialize();
        return new ServletRegistrationBean<>(new MetricsServlet(), metricsPath);
    }
}
