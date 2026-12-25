package com.example.kingview.demo.writesnimei.bean;

import com.example.kingview.demo.writesnimei.db.DBConfig;
import java.util.Date;

public class QuetKv extends BaseEntity {
    public static final String TABLE_NAME = "quetkv";

    private long id;

    private String quetSn;

    private String kvSn;

    private String createTime;

    public long getId() {
        return this.id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getQuetSn() {
        return this.quetSn;
    }

    public void setQuetSn(String quetSn) {
        this.quetSn = quetSn;
    }

    public String getKvSn() {
        return this.kvSn;
    }

    public void setKvSn(String kvSn) {
        this.kvSn = kvSn;
    }

    public String getCreateTime() {
        return this.createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public String getCreateTableSQL() {
        String sql = "CREATE TABLE IF NOT EXISTS `quetkv` (  `id` bigint NOT NULL AUTO_INCREMENT COMMENT ,  `quetSn` varchar(1024) DEFAULT NULL COMMENT ,  `kvSn` varchar(1024) DEFAULT NULL COMMENT ,  `createTime` varchar(512) DEFAULT NULL COMMENT ,  PRIMARY KEY (`id`)   ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT ";
        return sql;
    }

    public static String dropTableSQL() {
        return "SET FOREIGN_KEY_CHECKS = 0;\nDROP TABLE IF EXISTS quetkv;\nSET FOREIGN_KEY_CHECKS = 1; ";
    }

    public static String getInsertSQL(QuetKv infor) {
        String sql = "INSERT INTO `quetkv` \n(quetSn, kvSn, createTime) \nVALUES \n('" + infor.getQuetSn() + "', '" + infor.getKvSn() + "', '" + DBConfig.fomateDateStr(new Date()) + "');\n";
        return sql;
    }

    public static String getSearchSQLWithQuetSn(String quetSn) {
        String sql = "SELECT id, quetSn, kvSn, createTime FROM `quetkv` WHERE quetSn = '" + quetSn + "';";
        return sql;
    }

    public static String getSearchSQLWithQuetSn(String quetSn, String kvSn) {
        String sql = "SELECT id, quetSn, kvSn, createTime FROM `quetkv` WHERE quetSn = '" + quetSn + "' and kvSn ='" + kvSn + "';";
        return sql;
    }

    public static String getSearchSQLWithKvSn(String kvSn) {
        String sql = "SELECT id, quetSn, kvSn, createTime FROM `quetkv` WHERE kvSn = '" + kvSn + "';";
        return sql;
    }

    public static String getDelSqlWithId(String id) {
        String sql = "delete from quetkv where id =" + id + ";";
        return sql;
    }

    public static String getDelAllSql() {
        String sql = "delete from quetkv where id is not NULL ;";
        return sql;
    }

    public static String getSearchSqlWithId(String id) {
        String sql = "SELECT id, quetSn, kvSn, createTime FROM `quetkv` WHERE id = '" + id + "';";
        return sql;
    }

    public static String getUpdateSql(QuetKv quetKv) {
        String sql = "update quetkv set quetSn = '" + quetKv.getQuetSn() + "',  kvSn='" + quetKv.getKvSn() + "' where id = " + quetKv.getId();
        return sql;
    }

    public static String getSearchSQLWithPage(int page, int count) {
        int start = (page - 1) * count;
        int end = page * count;
        String sql = "SELECT id, quetSn, kvSn, createTime FROM `quetkv` \nORDER BY id DESC \nLIMIT " + start + ", " + end + "; ";
        return sql;
    }

    public void showLog() {
        System.out.println("id :: " + this.id + ", quetSn " + this.quetSn + ", kvSn: " + this.kvSn + " ,createTime : " + this.createTime);
    }
}
