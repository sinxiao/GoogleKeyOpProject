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

import com.example.kingview.demo.writesnimei.bean.QuetKv;
import com.example.kingview.demo.writesnimei.db.ConnectionPool;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// 中文：quetkv 表的数据访问：建表/删表、按模组 SN、KV SN 或两者组合查询、分页与整表删除。
// EN: Data access for quetkv: create/drop table, lookup by module SN, KV SN or both, paging and full-table delete.
public class QuetKvDAO extends BaseDAO<QuetKv> {
    protected String getTableName() {
        return "device_infor";
    }

    protected QuetKv mapResultSetToEntity(ResultSet rs) throws SQLException {
        QuetKv quetKv = new QuetKv();
        quetKv.setId(rs.getLong("id"));
        quetKv.setQuetSn(rs.getString("quetsn"));
        quetKv.setKvSn(rs.getString("kvsn"));
        quetKv.setCreateTime(rs.getString("createtime"));
        return quetKv;
    }

    public int dropTable() throws SQLException {
        String sql = QuetKv.dropTableSQL();

        try {
            return ConnectionPool.executeUpdate(sql);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public int onCreateTable() throws SQLException {
        String sql = (new QuetKv()).getCreateTableSQL();

        try {
            return ConnectionPool.executeUpdate(sql);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public int create(QuetKv entity) throws SQLException {
        String sql = QuetKv.getInsertSQL(entity);

        try {
            return ConnectionPool.executeUpdate(sql);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public int deleteById(String id) throws SQLException {
        String sql = QuetKv.getDelSqlWithId(id);

        try {
            return ConnectionPool.executeUpdate(sql);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public List<QuetKv> searchWithQuetSn(String quetSn) throws SQLException {
        String sql = QuetKv.getSearchSQLWithQuetSn(quetSn);
        return this.searchWithSql(sql);
    }

    public List<QuetKv> searchWithQuetAndKvSn(String quetSn, String kvSn) throws SQLException {
        String sql = QuetKv.getSearchSQLWithQuetSn(quetSn, kvSn);
        return this.searchWithSql(sql);
    }

    public List<QuetKv> searchWithKvSn(String kvSn) throws SQLException {
        String sql = QuetKv.getSearchSQLWithKvSn(kvSn);
        return this.searchWithSql(sql);
    }

    public List<QuetKv> searchWithId(String id) throws SQLException {
        String sql = QuetKv.getSearchSqlWithId(id);
        return this.searchWithSql(sql);
    }

    // 中文：统一查询出口：执行 SQL 并逐行映射成 QuetKv，所有 searchWith* 都复用它。
    // EN: Single query outlet: runs the SQL and maps every row to QuetKv, reused by all searchWith* methods.
    private List<QuetKv> searchWithSql(String sql) throws SQLException {
        ResultSet resultSet = null;
        Connection connection = null;

        try {
            connection = ConnectionPool.getConnection();
        } catch (Exception e) {
            e.printStackTrace();
        }

        try {
            resultSet = ConnectionPool.executeQuery(connection, sql);
        } catch (Exception e) {
            e.printStackTrace();
        }

        List<QuetKv> quetKvs = new ArrayList();

        while(resultSet.next()) {
            QuetKv quetKv = this.mapResultSetToEntity(resultSet);
            quetKvs.add(quetKv);
        }

        connection.close();
        return quetKvs;
    }

    public int update(QuetKv quetKv) throws SQLException {
        String sql = QuetKv.getUpdateSql(quetKv);

        try {
            return ConnectionPool.executeUpdate(sql);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public List<QuetKv> queryByPage(int page, int count) throws SQLException {
        String sql = QuetKv.getSearchSQLWithPage(page, count);
        List<QuetKv> list = new ArrayList();
        ResultSet resultSet = null;
        Connection connection = null;

        try {
            connection = ConnectionPool.getConnection();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        try {
            resultSet = ConnectionPool.executeQuery(connection, sql);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        while(resultSet.next()) {
            QuetKv quetKv = this.mapResultSetToEntity(resultSet);
            list.add(quetKv);
        }

        connection.close();
        return list;
    }

    public int deleteAll() throws SQLException {
        String sql = QuetKv.getDelAllSql();

        try {
            return ConnectionPool.executeUpdate(sql);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public int delete(int id) throws SQLException {
        String sql = QuetKv.getDelSqlWithId("" + id);

        try {
            return ConnectionPool.executeUpdate(sql);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
