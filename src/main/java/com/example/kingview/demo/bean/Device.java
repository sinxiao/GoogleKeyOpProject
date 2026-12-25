package com.example.kingview.demo.bean;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

@DatabaseTable(tableName = "device")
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
