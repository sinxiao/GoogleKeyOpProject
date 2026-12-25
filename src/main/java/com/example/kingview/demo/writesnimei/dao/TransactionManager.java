/*
 * KingView GoogleKey Biz Project
 * 版权说明 / Copyright Notice
 * 中文：版权所有，作者保留一切权利。本工程仅供研究与技术交流使用，切勿商用；如需商用，须事先取得作者书面许可。
 * EN: All rights reserved by the author. This project is provided for research and technical exchange only;
 *     any commercial use requires prior written permission from the author.
 */
package com.example.kingview.demo.writesnimei.dao;

import com.example.kingview.demo.writesnimei.db.ConnectionPool;
import java.sql.Connection;
import java.sql.SQLException;

// 中文：事务模板：关自动提交 → 执行回调 → commit；任何异常 rollback 后原样抛出，调用方据此判定整体成败。
// EN: Transaction template: disable auto-commit -> run the callback -> commit; any exception rolls back and is rethrown so the caller can judge the whole unit.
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
