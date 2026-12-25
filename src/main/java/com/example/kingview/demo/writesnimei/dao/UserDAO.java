/*
 * KingView GoogleKey Biz Project
 * 版权说明 / Copyright Notice
 * 中文：版权所有，作者保留一切权利。本工程仅供研究与技术交流使用，切勿商用；如需商用，须事先取得作者书面许可。
 * EN: All rights reserved by the author. This project is provided for research and technical exchange only;
 *     any commercial use requires prior written permission from the author.
 */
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

// 中文：users 表的数据访问（占位）：只实现了创建，主流程未使用。
// EN: Data access for the users table (placeholder): only create is implemented and the main flow never uses it.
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
