/*
 * KingView GoogleKey Biz Project
 * 版权说明 / Copyright Notice
 * 中文：版权所有，作者保留一切权利。本工程仅供研究与技术交流使用，切勿商用；如需商用，须事先取得作者书面许可。
 * EN: All rights reserved by the author. This project is provided for research and technical exchange only;
 *     any commercial use requires prior written permission from the author.
 */
package com.example.kingview.demo.writesnimei.db;

import com.mchange.v2.c3p0.ComboPooledDataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

// 中文：c3p0 连接池封装：可在本机库与车间共享库之间切换，并向 DAO 层提供取连接、执行更新、执行查询的静态入口。
// EN: c3p0 pool wrapper: switches between the local and the shared workshop database and exposes static helpers for the DAO layer to borrow connections and run updates or queries.
public class ConnectionPool {
    private static ComboPooledDataSource dataSource;

    private static boolean local = true;

    public static void setLocal(boolean local) {
        ConnectionPool.local = local;
    }

    // 中文：初始化连接池（驱动、URL、账号口令、池容量：max 74 / min 8 / initial 6 / acquire 6 / maxStatements 240）；重复调用会重建数据源。
    // EN: Initialises the pool (driver, URL, credentials, sizing: max 74 / min 8 / initial 6 / acquire 6 / maxStatements 240); calling it again rebuilds the data source.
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

    // 中文：借一个连接；调用方负责 close，否则会耗尽池。
    // EN: Borrows a connection; the caller must close it or the pool drains.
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
