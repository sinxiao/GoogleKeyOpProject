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
