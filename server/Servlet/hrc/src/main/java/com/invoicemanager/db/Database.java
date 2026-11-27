package com.invoicemanager.db;

import com.invoicemanager.Config;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import javax.sql.DataSource;

/**
 * Shared connection pool. The original code opened a new connection for every
 * request and never closed it, which eventually exhausts MySQL's connection limit.
 */
public final class Database {

    private static volatile HikariDataSource dataSource;

    private Database() {
    }

    public static DataSource dataSource() {
        HikariDataSource ds = dataSource;
        if (ds == null) {
            synchronized (Database.class) {
                ds = dataSource;
                if (ds == null) {
                    dataSource = ds = create();
                }
            }
        }
        return ds;
    }

    private static HikariDataSource create() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(Config.dbUrl());
        config.setUsername(Config.dbUser());
        config.setPassword(Config.dbPassword());
        config.setMaximumPoolSize(Integer.parseInt(Config.get("DB_POOL_SIZE", "10")));
        config.setPoolName("invoice-db");
        // Don't fail deployment if MySQL is still starting; requests will report the error instead.
        config.setInitializationFailTimeout(-1);
        return new HikariDataSource(config);
    }

    public static synchronized void close() {
        if (dataSource != null) {
            dataSource.close();
            dataSource = null;
        }
    }
}
