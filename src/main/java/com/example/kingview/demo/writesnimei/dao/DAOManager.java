/*
 * KingView GoogleKey Biz Project
 * 版权说明 / Copyright Notice
 * 中文：版权所有，作者保留一切权利。本工程仅供研究与技术交流使用，切勿商用；如需商用，须事先取得作者书面许可。
 * EN: All rights reserved by the author. This project is provided for research and technical exchange only;
 *     any commercial use requires prior written permission from the author.
 */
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

// 中文：DAO 门面：持有 DeviceInforDAO / QuetKvDAO 单例，并把"写号成功"这一业务动作封装成事务（createSnAndJoin）。
// EN: DAO facade: keeps the DeviceInforDAO / QuetKvDAO singletons and wraps the business step "write succeeded" into one transaction (createSnAndJoin).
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

    // 中文：按模组 SN 查已存在的记录，用于判断这个模组是否已经写过号。
    // EN: Looks up existing rows by module SN to tell whether the module was provisioned before.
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

    // 中文：取一条待写的 KingView 记录；注意调用方存在置 null 后仍调用 getQuectelsn() 的写法（已知 NPE 风险）。
    // EN: Fetches one pending KingView row; note a caller sets it to null and still calls getQuectelsn() (known NPE risk).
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

    // 中文：写号成功后的三笔事务：插入模组记录 + 原 KingView 记录置 status=1 并回填 quectelsn + 插入 quetkv 绑定；三笔全成才 commit，异常 rollback。
    // EN: The three writes of a successful provisioning, in one transaction: insert the module row, set the KingView row to status=1 and backfill quectelsn, insert the quetkv binding; commits only when all three succeed, rolls back otherwise.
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

    // 中文：单条整机记录入库（Excel 导入用）：SN 已存在则跳过或更新，不存在则插入。
    // EN: Stores a single whole-device row (used by Excel import): skips or updates when the SN exists, inserts otherwise.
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
