/*
 * KingView GoogleKey Biz Project
 * 版权说明 / Copyright Notice
 * 中文：版权所有，作者保留一切权利。本工程仅供研究与技术交流使用，切勿商用；如需商用，须事先取得作者书面许可。
 * EN: All rights reserved by the author. This project is provided for research and technical exchange only;
 *     any commercial use requires prior written permission from the author.
 */
package com.example.kingview.demo.writesnimei.db;

import com.example.kingview.demo.config.AppConfig;

import java.text.SimpleDateFormat;
import java.util.Date;

// 中文：数据库配置：远程（车间共享）与本地（localhost）两套地址与口令，全部来自外置配置（config/app.properties 的 db.*），源码中不再有密码。
// EN: Database settings: the remote (workshop) and local (localhost) URL and password all come from the external config (db.* in config/app.properties); no password lives in source any more.
public class DBConfig {
    private String url = AppConfig.get("db.url", "jdbc:mysql://192.168.0.10:3306/kv_db?serverTimezone=UTC");

    private String localurl = AppConfig.get("db.localUrl", "jdbc:mysql://localhost:3306/kv_db?serverTimezone=UTC");

    private String username = AppConfig.get("db.username", "root");

    private String password = AppConfig.get("db.password", "");

    private String localpassword = AppConfig.get("db.localPassword", "");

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
