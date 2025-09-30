package com.siber.siberanaliz.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;

@Configuration
public class HanaConfig {

    @Bean(name = "hanaDataSource")
    @ConfigurationProperties(prefix = "spring.datasource.hana")
    public DataSource hanaDataSource() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setUrl("jdbc:sap://120.100.216.238:30015");
        dataSource.setUsername("bazusers");
        dataSource.setPassword("B20az!2024");
        dataSource.setDriverClassName("com.sap.db.jdbc.Driver");
        return dataSource;
    }

    @Bean(name = "hanaJdbcTemplate")
    public JdbcTemplate hanaJdbcTemplate() {
        return new JdbcTemplate(hanaDataSource());
    }
}

