package com.example.kingview.demo.writesnimei.dao;

import com.example.kingview.demo.writesnimei.db.ConnectionPool;
import java.sql.Connection;
import java.sql.SQLException;

public class TransactionManager {
    public static void doInTransaction(TransactionCallback callback) throws Exception {
        Connection conn = null;
        try {
            conn = ConnectionPool.getConnection();
            conn.setAutoCommit(false);
            callback.execute(conn);
            conn.commit();
        } catch (SQLException e) {
            if (conn != null)
                conn.rollback();
            throw e;
        } finally {
            if (conn != null)
                conn.close();
        }
    }

    public static interface TransactionCallback {
        void execute(Connection param1Connection) throws SQLException;
    }
}
