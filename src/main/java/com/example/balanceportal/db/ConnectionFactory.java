package com.example.balanceportal.db;

import com.example.balanceportal.config.AppConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class ConnectionFactory {
    private static final String CLOUD_SQL_URL_TEMPLATE =
            "jdbc:mysql:///%s?socketFactory=com.google.cloud.sql.mysql.SocketFactory"
                    + "&cloudSqlInstance=%s"
                    + "&ipTypes=%s"
                    + "&cloudSqlRefreshStrategy=lazy";

    static {
        try {
            Class.forName("org.mariadb.jdbc.Driver");
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException exception) {
            throw new IllegalStateException("A required JDBC driver was not found on the classpath.", exception);
        }
    }

    private ConnectionFactory() {
    }

    public static Connection openConnection() throws SQLException {
        if (AppConfig.useCloudSql()) {
            String cloudSqlUrl = String.format(
                    CLOUD_SQL_URL_TEMPLATE,
                    AppConfig.dbName(),
                    AppConfig.cloudSqlInstanceConnectionName(),
                    AppConfig.cloudSqlIpTypes()
            );

            return DriverManager.getConnection(cloudSqlUrl, AppConfig.dbUser(), AppConfig.dbPassword());
        }

        return DriverManager.getConnection(AppConfig.dbUrl(), AppConfig.dbUser(), AppConfig.dbPassword());
    }
}
