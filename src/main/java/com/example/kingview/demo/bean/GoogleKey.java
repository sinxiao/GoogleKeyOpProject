package com.example.kingview.demo.bean;

import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

@DatabaseTable(tableName = "googlekey")
public class GoogleKey {
    @DatabaseField(id = true)
    private Integer id;

    @DatabaseField
    private String deviceId;

    @DatabaseField(columnName = "keyStr", dataType = DataType.STRING, width = 20000)
    private String keyStr;

    @DatabaseField
    private int status = 0;

    public int getStatus() {
        return this.status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public Integer getId() {
        return this.id;
    }

    public String getDeviceId() {
        return this.deviceId;
    }

    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getKeyStr() {
        return this.keyStr;
    }

    public void setKeyStr(String keyStr) {
        this.keyStr = keyStr;
    }
}
