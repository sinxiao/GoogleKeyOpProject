/*
 * KingView GoogleKey Biz Project
 * 版权说明 / Copyright Notice
 * 中文：版权所有，作者保留一切权利。本工程仅供研究与技术交流使用，切勿商用；如需商用，须事先取得作者书面许可。
 * EN: All rights reserved by the author. This project is provided for research and technical exchange only;
 *     any commercial use requires prior written permission from the author.
 */
package com.example.kingview.demo.writesnimei;

import com.example.kingview.demo.config.AppConfig;

import com.example.kingview.demo.writesnimei.bean.DeviceInfor;
import com.example.kingview.demo.writesnimei.bean.QuetKv;
import com.example.kingview.demo.writesnimei.dao.DAOManager;
import com.example.kingview.demo.writesnimei.dao.DeviceInforDAO;
import com.example.kingview.demo.writesnimei.dao.QuetKvDAO;
import com.example.kingview.demo.writesnimei.db.DBConfig;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Date;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

// 中文：残留工具类：三个业务方法体为空，另有旧的 MySQL 直连写法（open()），实际写号逻辑已全部迁到 WritSnIMEIWindow + DAO 层。
// EN: Leftover utility: the three business methods have empty bodies and there is a legacy direct-MySQL open(); the real write logic now lives in WritSnIMEIWindow plus the DAO layer.
public class WriteSnIMEIUtils {
    public static void readDeviceInfor(OperationCallbackListener listener) {}

    public static void writeDeviceInfor(DeviceInfor deviceInfor, OperationCallbackListener listener) {}

    public static void recordQuectelAndKingview(String snQt, String snKV, OperationCallbackListener listener) {}

    private static void open() {
        // 中文：旧直连写法也改为读外置配置，源码不再出现任何数据库密码。
        // EN: Even this legacy direct connection now reads the external config, so no database password remains in source.
        String url = AppConfig.get("db.url", "jdbc:mysql://192.168.0.10:3306/kv_db?serverTimezone=UTC");
        String user = AppConfig.get("db.username", "root");
        String password = AppConfig.get("db.password", "");
        ObservableList<String> items = FXCollections.observableArrayList();
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection conn = DriverManager.getConnection(url, user, password);
            System.out.println("Database connection established.");
            Statement stmt = conn.createStatement();
            String query = "SELECT * FROM remark";
            ResultSet rs = stmt.executeQuery(query);
            while (rs.next()) {
                String data = rs.getString("idremark");
                items.add(data);
            }
            rs.close();
            stmt.close();
            conn.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        DeviceInfor infor = new DeviceInfor();
        infor.setImei("1111111111111" + System.currentTimeMillis());
        infor.setImei2("2222222222222" + System.currentTimeMillis());
        infor.setSn("1234533");
        infor.setMeid("9585858");
        infor.setType("kingview");
        infor.setCreateTime(DBConfig.fomateDateStr(new Date()));
        infor.setUpdateTime(DBConfig.fomateDateStr(new Date()));
        try {
            DeviceInforDAO deviceInforDAO = DAOManager.getDeviceInforDAO();
            List<DeviceInfor> deviceInfors = deviceInforDAO.queryBySn("1234533");
            if (deviceInfors.size() == 0)
                deviceInforDAO.create(infor);
            if (deviceInfors.size() > 1) {
                for (DeviceInfor deviceInfor : deviceInfors) {
                    deviceInfor.showLog();
                    deviceInforDAO.delete(deviceInfor.getId().intValue());
                }
            } else {
                deviceInfors = deviceInforDAO.queryBySn("1234533");
                ((DeviceInfor)deviceInfors.get(0)).showLog();
            }
            QuetKvDAO quetKvDAO = DAOManager.getQuetKvDAO();
            QuetKv quetKv = new QuetKv();
            quetKv.setKvSn("12345678" + System.currentTimeMillis());
            quetKv.setQuetSn("96969696" + System.currentTimeMillis());
            quetKvDAO.create(quetKv);
            quetKvDAO.create(quetKv);
            quetKvDAO.create(quetKv);
            List<QuetKv> quetKvs = quetKvDAO.queryByPage(1, 20);
            for (QuetKv quetKv1 : quetKvs) {
                quetKv1.showLog();
                quetKvDAO.delete((int)quetKv1.getId());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static interface OperationCallbackListener {
        void onSucess(String param1String, Object param1Object);

        void onFail(String param1String);
    }
}
