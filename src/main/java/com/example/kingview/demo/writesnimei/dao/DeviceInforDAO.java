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

import com.example.kingview.demo.writesnimei.bean.DeviceInfor;
import com.example.kingview.demo.writesnimei.db.ConnectionPool;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// 中文：device_infor 表的数据访问：建表/删表、按 SN 或 SN+IMEI 查询、按类型分页、整表删除；SQL 由 DeviceInfor 的静态方法生成。
// EN: Data access for device_infor: create/drop table, lookup by SN or SN+IMEI, paged queries by type and full-table delete; SQL comes from the DeviceInfor static builders.
public class DeviceInforDAO extends BaseDAO<DeviceInfor> {
    protected String getTableName() {
        return "device_infor";
    }

    public int dropTable() throws Exception {
        String sql = DeviceInfor.dropTableSQL();
        int affectedRows = 0;
        Connection conn = ConnectionPool.getConnection();

        try {
            PreparedStatement pstmt = conn.prepareStatement(sql, 1);

            try {
                affectedRows = pstmt.executeUpdate();
                conn.close();
            } catch (Throwable var9) {
                if (pstmt != null) {
                    try {
                        pstmt.close();
                    } catch (Throwable var8) {
                        var9.addSuppressed(var8);
                    }
                }

                throw var9;
            }

            if (pstmt != null) {
                pstmt.close();
            }
        } catch (Throwable var10) {
            if (conn != null) {
                try {
                    conn.close();
                } catch (Throwable var7) {
                    var10.addSuppressed(var7);
                }
            }

            throw var10;
        }

        if (conn != null) {
            conn.close();
        }

        return affectedRows;
    }

    public int onCreateTable() throws Exception {
        String sql = (new DeviceInfor()).getCreateTableSQL();
        return ConnectionPool.executeUpdate(sql);
    }

    protected DeviceInfor mapResultSetToEntity(ResultSet rs) throws SQLException {
        DeviceInfor deviceInfor = new DeviceInfor();
        deviceInfor.setId(rs.getLong("id"));
        deviceInfor.setImei(rs.getString("imei"));
        deviceInfor.setImei2(rs.getString("imei2"));
        deviceInfor.setMeid(rs.getString("meid"));
        deviceInfor.setSn(rs.getString("sn"));
        deviceInfor.setStatus(rs.getString("status"));
        deviceInfor.setType(rs.getString("type"));
        deviceInfor.setQuectelsn(rs.getString("quectelsn"));
        deviceInfor.setCreateTime(rs.getString("createtime"));
        deviceInfor.setUpdateTime(rs.getString("updatetime"));
        return deviceInfor;
    }

    public int create(DeviceInfor entity) throws SQLException {
        String sql = DeviceInfor.getInsertSQL(entity);

        try {
            return ConnectionPool.executeUpdate(sql);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public int update(DeviceInfor entity) throws SQLException {
        String sql = DeviceInfor.getUpdateSQL(entity);

        try {
            return ConnectionPool.executeUpdate(sql);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // 中文：按 SN 精确查询全部命中记录：写号前用它判断"记录数是否为 1"，多于一条说明数据重复。
    // EN: Finds every row with the SN; the write flow uses it to require exactly one row, more than one meaning duplicated data.
    public List<DeviceInfor> queryBySn(String sn) throws Exception {
        String sql = DeviceInfor.getSearchSQLWithSn(sn);
        System.out.println("sql: " + sql);
        List<DeviceInfor> list = new ArrayList();
        Connection conn = ConnectionPool.getConnection();

        try {
            PreparedStatement pstmt = conn.prepareStatement(sql);
            ResultSet resultSet = pstmt.executeQuery();
            ResultSetMetaData rsmd = resultSet.getMetaData();
            int columnCount = rsmd.getColumnCount();
            if (columnCount > 0) {
                while(resultSet.next()) {
                    DeviceInfor deviceInfor = this.mapResultSetToEntity(resultSet);
                    list.add(deviceInfor);
                }
            }

            conn.close();
        } catch (Throwable var11) {
            if (conn != null) {
                try {
                    conn.close();
                } catch (Throwable var10) {
                    var11.addSuppressed(var10);
                }
            }

            throw var11;
        }

        if (conn != null) {
            conn.close();
        }

        return list;
    }

    public List<DeviceInfor> queryBySn(String sn, String imei) throws Exception {
        String sql = DeviceInfor.getSearchSQLWithSn(sn, imei);
        System.out.println("sql: " + sql);
        List<DeviceInfor> list = new ArrayList();
        Connection conn = ConnectionPool.getConnection();

        try {
            PreparedStatement pstmt = conn.prepareStatement(sql);
            ResultSet resultSet = pstmt.executeQuery();
            ResultSetMetaData rsmd = resultSet.getMetaData();
            int columnCount = rsmd.getColumnCount();
            if (columnCount > 0) {
                while(resultSet.next()) {
                    DeviceInfor deviceInfor = this.mapResultSetToEntity(resultSet);
                    list.add(deviceInfor);
                }
            }

            conn.close();
        } catch (Throwable var12) {
            if (conn != null) {
                try {
                    conn.close();
                } catch (Throwable var11) {
                    var12.addSuppressed(var11);
                }
            }

            throw var12;
        }

        if (conn != null) {
            conn.close();
        }

        return list;
    }

    // 中文：按 type 分页遍历，供导出 Excel 时逐页取数。
    // EN: Paged iteration by type, used by the Excel export to fetch page by page.
    public List<DeviceInfor> queryByPage(int page, int count, String type) throws Exception {
        String sql = DeviceInfor.getSearchSQLWithPage(page, count, type);
        System.out.println("sql :: " + sql);
        List<DeviceInfor> list = new ArrayList();
        Connection conn = ConnectionPool.getConnection();

        try {
            PreparedStatement pstmt = conn.prepareStatement(sql);
            ResultSet resultSet = pstmt.executeQuery();

            while(resultSet.next()) {
                DeviceInfor deviceInfor = this.mapResultSetToEntity(resultSet);
                list.add(deviceInfor);
            }

            conn.close();
        } catch (Throwable var11) {
            if (conn != null) {
                try {
                    conn.close();
                } catch (Throwable var10) {
                    var11.addSuppressed(var10);
                }
            }

            throw var11;
        }

        if (conn != null) {
            conn.close();
        }

        return list;
    }

    // 中文：不带 type 的分页重载；注意循环里缺少 rs.next() 的首次推进（已知缺陷），可能漏首行或抛异常。
    // EN: Paged overload without type; the loop misses the initial rs.next() (known defect), so it may skip the first row or throw.
    public List<DeviceInfor> queryByPage(int page, int count) throws Exception {
        String sql = DeviceInfor.getSearchSQLWithPage(page, count, "");
        List<DeviceInfor> list = new ArrayList();
        Connection conn = ConnectionPool.getConnection();

        try {
            PreparedStatement pstmt = conn.prepareStatement(sql);
            ResultSet resultSet = pstmt.executeQuery();

            do {
                DeviceInfor deviceInfor = this.mapResultSetToEntity(resultSet);
                list.add(deviceInfor);
            } while(resultSet.next());

            conn.close();
        } catch (Throwable var10) {
            if (conn != null) {
                try {
                    conn.close();
                } catch (Throwable var9) {
                    var10.addSuppressed(var9);
                }
            }

            throw var10;
        }

        if (conn != null) {
            conn.close();
        }

        return list;
    }

    public int deleteAll() {
        String sql = DeviceInfor.getDelAllSQL();

        try {
            return ConnectionPool.executeUpdate(sql);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public int delete(int id) throws SQLException {
        String sql = DeviceInfor.getDelSQL("" + id);

        try {
            return ConnectionPool.executeUpdate(sql);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
