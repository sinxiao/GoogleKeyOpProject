/*
 * KingView GoogleKey Biz Project
 * 版权说明 / Copyright Notice
 * 中文：版权所有，作者保留一切权利。本工程仅供研究与技术交流使用，切勿商用；如需商用，须事先取得作者书面许可。
 * EN: All rights reserved by the author. This project is provided for research and technical exchange only;
 *     any commercial use requires prior written permission from the author.
 */
package com.example.kingview.demo.writesnimei.db;

import java.text.SimpleDateFormat;
import java.util.Date;

// 中文：数据库配置：远程（车间共享 192.168.0.10:3306/kv_db）与本地（localhost:3306/kv_db）两套地址与口令；注意默认口令硬编码在源码里（已知问题）。
// EN: Database settings: both the remote (workshop 192.168.0.10:3306/kv_db) and local (localhost:3306/kv_db) URL and password are kept here; the defaults are hard-coded in source (known issue).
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
