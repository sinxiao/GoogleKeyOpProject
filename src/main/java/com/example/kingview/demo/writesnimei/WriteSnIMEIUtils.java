package com.example.kingview.demo.writesnimei;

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

public class WriteSnIMEIUtils {
    public static void readDeviceInfor(OperationCallbackListener listener) {}

    public static void writeDeviceInfor(DeviceInfor deviceInfor, OperationCallbackListener listener) {}

    public static void recordQuectelAndKingview(String snQt, String snKV, OperationCallbackListener listener) {}

    private static void open() {
        String url = "jdbc:mysql://192.168.0.10:3306/KV_DB?serverTimezone=UTC";
        String user = "root";
        String password = "123456aA.";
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
