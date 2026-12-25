/*
 * KingView GoogleKey Biz Project
 * 版权说明 / Copyright Notice
 * 中文：版权所有，作者保留一切权利。本工程仅供研究与技术交流使用，切勿商用；如需商用，须事先取得作者书面许可。
 * EN: All rights reserved by the author. This project is provided for research and technical exchange only;
 *     any commercial use requires prior written permission from the author.
 */
package com.example.kingview.demo.bean;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

@DatabaseTable(tableName = "device")
// 中文：H2 表 device 的实体：一次成功写入的流水（keybox deviceId、SN、IMEI、IMEI2、写入时间），是"一台机器 ↔ 一把 key"的唯一凭据。
// EN: Entity of the H2 table device: one successful write (keybox deviceId, SN, IMEI, IMEI2, timestamp) and the only proof of the "one device <-> one key" relation.
public class Device {
    @DatabaseField(id = true)
    private Integer id;

    @DatabaseField
    private String deviceId;

    @DatabaseField
    private String sn;

    @DatabaseField
    private String imei;

    @DatabaseField
    private String imei2;

    @DatabaseField
    private String initDate;

    public Integer getId() {
        return this.id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getDeviceId() {
        return this.deviceId;
    }

    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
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

    public String getInitDate() {
        return this.initDate;
    }

    public void setInitDate(String initDate) {
        this.initDate = initDate;
    }
}
