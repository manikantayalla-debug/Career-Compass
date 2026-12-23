package com.careercompass.config;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.jdbc.core.JdbcTemplate;

class DatabaseIndexInitializerTest {

    @Test
    void executesAllIndexStatementsOnPostgreSql() throws Exception {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        DataSource dataSource = mock(DataSource.class);
        Connection connection = mock(Connection.class);
        DatabaseMetaData metaData = mock(DatabaseMetaData.class);

        when(jdbcTemplate.getDataSource()).thenReturn(dataSource);
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.getMetaData()).thenReturn(metaData);
        when(metaData.getDatabaseProductName()).thenReturn("PostgreSQL");

        DatabaseIndexInitializer initializer = new DatabaseIndexInitializer(jdbcTemplate);
        initializer.run(new DefaultApplicationArguments());

        verify(jdbcTemplate, times(DatabaseIndexInitializer.POSTGRES_INDEX_STATEMENTS.size()))
                .execute(anyString());
    }

    @Test
    void skipsIndexStatementsWhenNotPostgreSql() throws Exception {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        DataSource dataSource = mock(DataSource.class);
        Connection connection = mock(Connection.class);
        DatabaseMetaData metaData = mock(DatabaseMetaData.class);

        when(jdbcTemplate.getDataSource()).thenReturn(dataSource);
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.getMetaData()).thenReturn(metaData);
        when(metaData.getDatabaseProductName()).thenReturn("H2");

        DatabaseIndexInitializer initializer = new DatabaseIndexInitializer(jdbcTemplate);
        initializer.run(new DefaultApplicationArguments());

        verify(jdbcTemplate, never()).execute(anyString());
    }
}
