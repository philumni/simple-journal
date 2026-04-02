package com.example.balanceportal.config;

public final class AppConfig {
    public static final String SESSION_CUSTOMER_ID = "customerId";

    private AppConfig() {
    }

    public static String dbUrl() {
        return env(
                "JOURNAL_DB_URL",
                "jdbc:mariadb://localhost:3306/journal_app"
        );
    }

    public static String dbName() {
        return env("JOURNAL_DB_NAME", "journal_app");
    }

    public static String dbUser() {
        return env("JOURNAL_DB_USER", "journal_user");
    }

    public static String dbPassword() {
        return env("JOURNAL_DB_PASSWORD", "journal_password");
    }

    public static String appName() {
        return env("JOURNAL_APP_NAME", "Quiet Pages Journal");
    }

    public static String cloudSqlInstanceConnectionName() {
        return env("JOURNAL_CLOUD_SQL_INSTANCE", "");
    }

    public static String cloudSqlIpTypes() {
        return env("JOURNAL_CLOUD_SQL_IP_TYPES", "PUBLIC");
    }

    public static boolean useCloudSql() {
        return !cloudSqlInstanceConnectionName().isBlank();
    }

    private static String env(String key, String fallback) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? fallback : value;
    }
}
