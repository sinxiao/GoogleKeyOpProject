package com.example.kingview.demo.writesnimei.dao;

import com.example.kingview.demo.writesnimei.bean.DeviceInfor;
import com.example.kingview.demo.writesnimei.bean.QuetKv;
import com.example.kingview.demo.writesnimei.db.ConnectionPool;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class DAOManager {
    private static DeviceInforDAO deviceInforDAO = new DeviceInforDAO();

    private static QuetKvDAO quetKvDAO = new QuetKvDAO();

    static {
        ConnectionPool.init();
        try {
            int create = deviceInforDAO.onCreateTable();
            System.out.println("create :: " + create);
            create = quetKvDAO.onCreateTable();
            System.out.println("create :: " + create);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void initFirst() {
        ConnectionPool.init();
        try {
            int create = deviceInforDAO.onCreateTable();
            System.out.println("create :: " + create);
            create = quetKvDAO.onCreateTable();
            System.out.println("create :: " + create);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static DeviceInforDAO getDeviceInforDAO() {
        return deviceInforDAO;
    }

    public static List<DeviceInfor> checkSameQuectelSn(String sn) {
        try {
            Connection connection = ConnectionPool.getConnection();
            ResultSet set = ConnectionPool.executeQuery(connection, DeviceInfor.checkSameQuectelSn(sn));
            List<DeviceInfor> deviceInforList = new ArrayList<>();
            while (set.next()) {
                DeviceInfor deviceInfor = deviceInforDAO.mapResultSetToEntity(set);
                deviceInforList.add(deviceInfor);
            }
            connection.close();
            return deviceInforList;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static DeviceInfor getKvDeviceInfor() {
        try {
            Connection connection = ConnectionPool.getConnection();
            ResultSet set = ConnectionPool.executeQuery(connection, DeviceInfor.getOneKVDeviceInforSearchSQL());
            List<DeviceInfor> deviceInforList = new ArrayList<>();
            while (set.next()) {
                DeviceInfor deviceInfor1 = deviceInforDAO.mapResultSetToEntity(set);
                deviceInforList.add(deviceInfor1);
            }
            Random random = new Random();
            int idx = random.nextInt(deviceInforList.size());
            DeviceInfor deviceInfor = deviceInforList.get(idx);
            connection.close();
            return deviceInfor;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static QuetKvDAO getQuetKvDAO() {
        return quetKvDAO;
    }

    public static int createSnAndJoin(DeviceInfor quect, DeviceInfor kv) {
        Connection connection = null;
        int update = 0;
        try {
            kv.setStatus("1");
            kv.setQuectelsn(quect.getSn());
            quect.setType("quectel");
            String sql = DeviceInfor.getInsertSQL(quect);
            String sql2 = DeviceInfor.getUpdateSQL(kv);
            QuetKv quetKv = new QuetKv();
            quetKv.setKvSn(kv.getSn());
            quetKv.setQuetSn(quect.getSn());
            String sql3 = QuetKv.getInsertSQL(quetKv);
            connection = ConnectionPool.getConnection();
            connection.setAutoCommit(false);
            List<DeviceInfor> quectDevices = getDeviceInforDAO().queryBySn(quect.getSn(), quect.getImei());
            if (quectDevices == null || quectDevices.size() == 0) {
                update += ConnectionPool.executeUpdate(connection, sql);
            } else {
                update++;
            }
            update += ConnectionPool.executeUpdate(connection, sql2);
            List<QuetKv> quetKvs = getQuetKvDAO().searchWithQuetAndKvSn(quetKv.getQuetSn(), kv.getSn());
            if (quetKvs.size() == 0) {
                update += ConnectionPool.executeUpdate(connection, sql3);
            } else {
                update++;
            }
            if (update == 3) {
                connection.commit();
            } else {
                connection.rollback();
            }
        } catch (Exception e) {
            e.printStackTrace();
            try {
                if (connection != null)
                    connection.rollback();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        } finally {
            if (connection != null)
                try {
                    connection.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
        }
        return update;
    }

    public static void saveDeviceInfor(DeviceInfor deviceInfor) {
        try {
            List<DeviceInfor> deviceInforList = deviceInforDAO.queryBySn(deviceInfor.getSn());
            if (deviceInforList.size() == 0)
                deviceInforDAO.create(deviceInfor);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
