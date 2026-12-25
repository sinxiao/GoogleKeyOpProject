//
// Source code recreated from a .class file by IntelliJ IDEA
// (powered by FernFlower decompiler)
//

package com.example.kingview.demo.writesnimei.dao;

import com.example.kingview.demo.writesnimei.bean.User;
import com.example.kingview.demo.writesnimei.db.ConnectionPool;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UserDAO extends BaseDAO<User> {
    protected String getTableName() {
        return "users";
    }

    protected User mapResultSetToEntity(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(String.valueOf(rs.getInt("id")));
        user.setName(rs.getString("name"));
        user.setEmail(rs.getString("email"));
        return user;
    }

    public int create(User user) {
        String sql = "INSERT INTO users (name, email) VALUES (?, ?)";

        try {
            Connection conn = ConnectionPool.getConnection();

            int var17;
            try {
                PreparedStatement pstmt = conn.prepareStatement(sql, 1);

                try {
                    pstmt.setString(1, user.getName());
                    pstmt.setString(2, user.getEmail());
                    int affectedRows = pstmt.executeUpdate();
                    ResultSet generatedKeys = pstmt.getGeneratedKeys();

                    try {
                        if (generatedKeys.next()) {
                            user.setId(String.valueOf(generatedKeys.getInt(1)));
                        }
                    } catch (Throwable var12) {
                        if (generatedKeys != null) {
                            try {
                                generatedKeys.close();
                            } catch (Throwable var11) {
                                var12.addSuppressed(var11);
                            }
                        }

                        throw var12;
                    }

                    if (generatedKeys != null) {
                        generatedKeys.close();
                    }

                    conn.close();
                    var17 = affectedRows;
                } catch (Throwable var13) {
                    if (pstmt != null) {
                        try {
                            pstmt.close();
                        } catch (Throwable var10) {
                            var13.addSuppressed(var10);
                        }
                    }

                    throw var13;
                }

                if (pstmt != null) {
                    pstmt.close();
                }
            } catch (Throwable var14) {
                if (conn != null) {
                    try {
                        conn.close();
                    } catch (Throwable var9) {
                        var14.addSuppressed(var9);
                    }
                }

                throw var14;
            }

            if (conn != null) {
                conn.close();
            }

            return var17;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
