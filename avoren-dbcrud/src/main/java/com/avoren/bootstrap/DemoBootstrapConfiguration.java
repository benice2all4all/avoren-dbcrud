package com.avoren.bootstrap;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(DemoBootstrapProperties.class)
public class DemoBootstrapConfiguration {
}
