package com.example.kingview.demo.writesnimei.dao;

import com.example.kingview.demo.writesnimei.db.ConnectionPool;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public abstract class BaseDAO<T> {
    protected abstract String getTableName();

    protected abstract T mapResultSetToEntity(ResultSet paramResultSet) throws SQLException;

    public int create(T entity) throws SQLException {
        return -1;
    }

    public T read(int id) throws Exception {
        String sql = "SELECT * FROM " + getTableName() + " WHERE id = ?";
        Connection conn = ConnectionPool.getConnection();
        try {
            PreparedStatement pstmt = conn.prepareStatement(sql);
            try {
                pstmt.setInt(1, id);
                ResultSet rs = pstmt.executeQuery();
                T t = rs.next() ? mapResultSetToEntity(rs) : null;
                if (pstmt != null)
                    pstmt.close();
                if (conn != null)
                    conn.close();
                return t;
            } catch (Throwable throwable) {
                if (pstmt != null)
                    try {
                        pstmt.close();
                    } catch (Throwable throwable1) {
                        throwable.addSuppressed(throwable1);
                    }
                throw throwable;
            }
        } catch (Throwable throwable) {
            if (conn != null)
                try {
                    conn.close();
                } catch (Throwable throwable1) {
                    throwable.addSuppressed(throwable1);
                }
            throw throwable;
        }
    }

    public List<T> readAll() throws SQLException {
        return new ArrayList<>();
    }

    public int update(T entity) throws SQLException {
        return -1;
    }

    public int delete(int id) throws SQLException {
        return -1;
    }
}
