package com.tirocinio1.tirocinio1;

public record JdbcMysqlUrl(String originalUrl, String serverUrl, String databaseName) {
    private static final String PREFIX = "jdbc:mysql://";

    public static JdbcMysqlUrl parse(String url) {
        if (url == null || !url.startsWith(PREFIX)) {
            throw new ConfigurationException("HMI_DB_URL must be a MySQL JDBC URL starting with " + PREFIX);
        }

        int queryIndex = url.indexOf('?');
        String beforeQuery = queryIndex >= 0 ? url.substring(0, queryIndex) : url;
        String query = queryIndex >= 0 ? url.substring(queryIndex) : "";

        int slashIndex = beforeQuery.indexOf('/', PREFIX.length());
        if (slashIndex < 0 || slashIndex == beforeQuery.length() - 1) {
            throw new ConfigurationException("HMI_DB_URL must include a database name");
        }

        String databaseName = beforeQuery.substring(slashIndex + 1);
        if (databaseName.contains("/")) {
            throw new ConfigurationException("HMI_DB_URL must contain one database name path segment");
        }
        try {
            SqlIdentifier.requireSafe(databaseName);
        } catch (IllegalArgumentException e) {
            throw new ConfigurationException("HMI_DB_URL contains an unsafe database name: " + databaseName, e);
        }

        String serverUrl = beforeQuery.substring(0, slashIndex + 1) + query;
        return new JdbcMysqlUrl(url, serverUrl, databaseName);
    }
}
