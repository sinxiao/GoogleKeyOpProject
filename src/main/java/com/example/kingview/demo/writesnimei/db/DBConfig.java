package com.example.kingview.demo.writesnimei.db;

import java.text.SimpleDateFormat;
import java.util.Date;

public class DBConfig {
    private String url = "jdbc:mysql://192.168.0.10:3306/kv_db?serverTimezone=UTC";

    private String localurl = "jdbc:mysql://localhost:3306/kv_db?serverTimezone=UTC";

    private String username = "root";

    private String password = "123456aA.";

    private String localpassword = "123456";

    private int maxPoolSize = 12;

    public String getLocalurl() {
        return this.localurl;
    }

    public void setLocalurl(String localurl) {
        this.localurl = localurl;
    }

    public String getLocalpassword() {
        return this.localpassword;
    }

    public void setLocalpassword(String localpassword) {
        this.localpassword = localpassword;
    }

    public String getUrl() {
        return this.url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getUsername() {
        return this.username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return this.password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public int getMaxPoolSize() {
        return this.maxPoolSize;
    }

    public void setMaxPoolSize(int maxPoolSize) {
        this.maxPoolSize = maxPoolSize;
    }

    private static SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss:SSS");

    public static String fomateDateStr(Date date) {
        return sdf.format(date);
    }
}
