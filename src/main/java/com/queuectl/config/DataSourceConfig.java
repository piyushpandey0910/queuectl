package com.queuectl.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;

@Configuration
public class DataSourceConfig {

    @Bean
    public DataSource dataSource(DataSourceProperties properties) {
        HikariDataSource ds = properties.initializeDataSourceBuilder()
                .type(HikariDataSource.class)
                .build();
        ds.setMaximumPoolSize(1);
        ds.setConnectionTimeout(10000);
        ds.setAutoCommit(false);
        ds.setConnectionTestQuery("SELECT 1");
        ds.addDataSourceProperty("busy_timeout", "10000");
        return ds;
    }
}
