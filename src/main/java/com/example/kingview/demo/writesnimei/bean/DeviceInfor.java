package com.example.kingview.demo.writesnimei.bean;

import com.example.kingview.demo.writesnimei.db.DBConfig;
import java.util.Date;

public class DeviceInfor extends BaseEntity {
    public static final String KINGVIEW = "kingview";

    public static final String QUECTEL = "quectel";

    public static final String TABLE_NAME = "device_infor";

    private Long id;

    private String sn = "";

    private String imei = "";

    private String imei2 = "";

    private String meid = "";

    private String type = "";

    private String quectelsn = "";

    public String getQuectelsn() {
        return this.quectelsn;
    }

    public void setQuectelsn(String quectelsn) {
        this.quectelsn = quectelsn;
    }

    private String status = "0";

    private String createTime = DBConfig.fomateDateStr(new Date());

    private String updateTime = DBConfig.fomateDateStr(new Date());

    public Long getId() {
        return this.id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSn() {
        return this.sn;
    }

    public void setSn(String sn) {
        this.sn = sn;
    }

    public String getImei() {
        return this.imei;
    }

    public void setImei(String imei) {
        this.imei = imei;
    }

    public String getImei2() {
        return this.imei2;
    }

    public void setImei2(String imei2) {
        this.imei2 = imei2;
    }

    public String getMeid() {
        return this.meid;
    }

    public void setMeid(String meid) {
        this.meid = meid;
    }

    public String getType() {
        return this.type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getCreateTime() {
        return this.createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public void showLog() {
        System.out.println("id:" + this.id + ", sn: " + this.sn + ", imei:" + this.imei + " imei2: " + this.imei2 + " type: " + this.type + " create: " + this.createTime);
    }

    public String getStatus() {
        return this.status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getUpdateTime() {
        return this.updateTime;
    }

    public void setUpdateTime(String updateTime) {
        this.updateTime = updateTime;
    }

    public String getCreateTableSQL() {
        return "CREATE TABLE IF NOT EXISTS `device_infor` (\n  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '\n  `sn` varchar(1024) DEFAULT NULL COMMENT '\n  `imei` varchar(1024) DEFAULT NULL COMMENT 'IMEI\n  `imei2` varchar(1024) DEFAULT NULL COMMENT 'IMEI\n  `meid` varchar(1024) DEFAULT NULL COMMENT 'MEID\n  `status` varchar(12) DEFAULT NULL COMMENT '0 : 1  2\n  `type` varchar(1024) DEFAULT NULL COMMENT '\n  `quectelsn` varchar(45) DEFAULT NULL COMMENT '\n  `createTime` varchar(512) DEFAULT NULL COMMENT '\n  `updateTime` varchar(512) DEFAULT NULL COMMENT '\n  PRIMARY KEY (`id`) \n  ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='";
    }

    public static String dropTableSQL() {
        return "SET FOREIGN_KEY_CHECKS = 0;\nDROP TABLE IF EXISTS device_infor;\nSET FOREIGN_KEY_CHECKS = 1; ";
    }

    public static String getInsertSQL(DeviceInfor infor) {
        String sql = "INSERT INTO `device_infor` \n(sn, imei, imei2, meid, status, type, quectelsn, createTime, updateTime) \nVALUES \n('" + infor.getSn() + "', '" + infor.getImei() + "', '" + infor.getImei2() + "', '" + infor.getMeid() + "', '" + infor.getStatus() + "', '" + infor.getType() + "','" + infor.getQuectelsn() + "' , '" + DBConfig.fomateDateStr(new Date()) + "', '" + DBConfig.fomateDateStr(new Date()) + "');\n";
        return sql;
    }

    public static String getUpdateSQL(DeviceInfor infor) {
        String sql = "";
        if (infor.getId().longValue() != -1L)
            sql = "UPDATE `device_infor` \nSET imei = '" + infor.getImei() + "' , imei2='" + infor.getImei2() + "', meid='" + infor.getMeid() + "',  status='" + infor.getStatus() + "', type='" + infor.getType() + "'  ,quectelsn='" + infor.getQuectelsn() + "' , updateTime = '" + DBConfig.fomateDateStr(new Date()) + "' \nWHERE id = " + infor.getId() + ";";
        return sql;
    }

    public static String getDelSQL(String id) {
        String sql = "";
        if (id != "-1" && id != "")
            sql = "DELETE FROM `device_infor` WHERE id = " + id + ";";
        return sql;
    }

    public static String getDelAllSQL() {
        String sql = "";
        sql = "DELETE FROM `device_infor` WHERE id is not NULL;";
        return sql;
    }

    public static String getSearchSQLWithId(String id) {
        String sql = "SELECT id,sn, imei, imei2, meid, status, type,quectelsn, createTime, updateTime FROM `device_infor` WHERE id = " + id + ";";
        return sql;
    }

    public static String getSearchSQLWithSn(String sn) {
        String sql = "SELECT id,sn, imei, imei2, meid, status, type, quectelsn, createTime, updateTime FROM `device_infor` WHERE sn = '" + sn + "';";
        return sql;
    }

    public static String getSearchSQLWithSn(String sn, String imei) {
        String sql = "SELECT id,sn, imei, imei2, meid, status, type, quectelsn, createTime, updateTime FROM `device_infor` WHERE sn = '" + sn + "' and imei='" + imei + "' ;";
        return sql;
    }

    public static String getOneKVDeviceInforSearchSQL() {
        return "select  id,sn, imei, imei2, meid,status, type,quectelsn, createTime, updateTime from device_infor where (status='0' or status is NULL) and type='kingview' order by id asc limit 10;";
    }

    public static String checkSameQuectelSn(String sn) {
        return "select  id,sn, imei, imei2, meid,status, type, quectelsn, createTime, updateTime from device_infor where quectelsn='" + sn + "' ;";
    }

    public static String getSearchSQLWithPage(int page, int count, String type) {
        int start = (page - 1) * count;
        int end = page * count;
        String sql = "";
        if (type == null || type == "") {
            sql = "SELECT id,sn, imei, imei2, meid,status, type,quectelsn, createTime, updateTime FROM `device_infor` \nORDER BY id DESC \nLIMIT " + start + ", " + end + "; ";
        } else {
            sql = "SELECT id,sn, imei, imei2, meid,status, type,quectelsn, createTime, updateTime FROM `device_infor` \n where type='" + type + "'  ORDER BY id DESC \nLIMIT " + start + ", " + end + " ; ";
        }
        return sql;
    }
}
