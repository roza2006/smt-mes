package com.smtmes.service;

import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;

@Component
public class DatabaseScriptRunner {
    private final DataSource dataSource;

    public DatabaseScriptRunner(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public void run(String classpathResource) {
        try (Connection connection = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(connection,
                    new EncodedResource(new ClassPathResource(classpathResource), StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("执行数据库脚本失败: " + classpathResource, e);
        }
    }
}
