package com.example.kingview.demo.writesnimei.db;

import com.mchange.v2.c3p0.ComboPooledDataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ConnectionPool {
    private static ComboPooledDataSource dataSource;

    private static boolean local = true;

    public static void setLocal(boolean local) {
        ConnectionPool.local = local;
    }

    public static void init() {
        DBConfig dbConfig = new DBConfig();
        dataSource = new ComboPooledDataSource();
        try {
            dataSource.setDriverClass("com.mysql.cj.jdbc.Driver");
            if (local) {
                dataSource.setJdbcUrl(dbConfig.getLocalurl());
                dataSource.setPassword(dbConfig.getLocalpassword());
            } else {
                dataSource.setJdbcUrl(dbConfig.getUrl());
                dataSource.setPassword(dbConfig.getPassword());
            }
            dataSource.setUser(dbConfig.getUsername());
            dataSource.setMaxPoolSize(74);
            dataSource.setMinPoolSize(8);
            dataSource.setInitialPoolSize(6);
            dataSource.setAcquireIncrement(6);
            dataSource.setMaxStatements(240);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static Connection getConnection() throws Exception {
        return dataSource.getConnection();
    }

    public static int executeUpdate(String sql) throws Exception {
        System.out.println("sql : " + sql);
        Connection connection = getConnection();
        PreparedStatement preparedStatement = connection.prepareStatement(sql, 1);
        int affectedRows = preparedStatement.executeUpdate();
        connection.close();
        System.out.println("affectedRows : " + affectedRows);
        return affectedRows;
    }

    public static int executeUpdate(Connection connection, String sql) throws SQLException {
        System.out.println("sql : " + sql);
        PreparedStatement preparedStatement = connection.prepareStatement(sql, 1);
        int affectedRows = preparedStatement.executeUpdate();
        System.out.println("affectedRows : " + affectedRows);
        return affectedRows;
    }

    public static int executeUpdateAutoCloseConnection(Connection connection, String sql) throws SQLException {
        System.out.println("sql : " + sql);
        PreparedStatement preparedStatement = connection.prepareStatement(sql, 1);
        int affectedRows = preparedStatement.executeUpdate();
        System.out.println("affectedRows : " + affectedRows);
        connection.close();
        return affectedRows;
    }

    public static ResultSet executeQuery(Connection connection, String sql) throws Exception {
        System.out.println("sql : " + sql);
        PreparedStatement preparedStatement = connection.prepareStatement(sql);
        ResultSet resultSet = preparedStatement.executeQuery();
        return resultSet;
    }
}
