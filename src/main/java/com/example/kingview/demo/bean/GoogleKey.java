/*
 * KingView GoogleKey Biz Project
 * 版权说明 / Copyright Notice
 * 中文：版权所有，作者保留一切权利。本工程仅供研究与技术交流使用，切勿商用；如需商用，须事先取得作者书面许可。
 * EN: All rights reserved by the author. This project is provided for research and technical exchange only;
 *     any commercial use requires prior written permission from the author.
 */
package com.example.kingview.demo.bean;

import com.j256.ormlite.field.DataType;
import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

@DatabaseTable(tableName = "googlekey")
// 中文：H2 表 googlekey 的实体：一条记录 = 一把 attestation key（14 位 deviceId + keybox 原文 + 状态）。状态 0 未使用 / 2 已占用 / 1 已写入。
// EN: Entity of the H2 table googlekey: one row is one attestation key (14-char deviceId + raw keybox + status). Status 0 unused / 2 reserved / 1 written.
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
