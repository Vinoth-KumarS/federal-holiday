package com.example.holidays.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI federalHolidaysOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Federal Holidays API")
                .version("1.0.0")
                .description("""
                        Manage the federal holidays of a country.

                        Countries are stored as data rather than compiled into the application, so
                        supporting a new country is a matter of inserting a row. Uploads are handled
                        by pluggable parsers, so supporting a new file format is a matter of adding
                        one implementation of HolidayFileParser.""")
                .contact(new Contact().name("Federal Holidays API"))
                .license(new License().name("MIT")));
    }
}
