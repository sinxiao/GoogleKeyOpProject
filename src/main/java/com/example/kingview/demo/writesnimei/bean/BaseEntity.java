/*
 * KingView GoogleKey Biz Project
 * 版权说明 / Copyright Notice
 * 中文：版权所有，作者保留一切权利。本工程仅供研究与技术交流使用，切勿商用；如需商用，须事先取得作者书面许可。
 * EN: All rights reserved by the author. This project is provided for research and technical exchange only;
 *     any commercial use requires prior written permission from the author.
 */
package com.example.kingview.demo.writesnimei.bean;

import java.lang.reflect.Field;

/**
 * 中文：实体基类——用反射读子类字段拼出 CREATE TABLE 语句，并把"建表 SQL"的能力交给子类实现；
 *     注意字段名直接作为列名使用（不做驼峰转下划线），所以子类字段必须与表列名一致。
 * EN: Entity base class — reflects over subclass fields to build CREATE TABLE and leaves the concrete table SQL to
 *     the subclass. Field names are used verbatim as column names (no camel-to-snake conversion).
 */
public abstract class BaseEntity {
    // 中文：按字段拼 CREATE TABLE IF NOT EXISTS；字段名与类型直接用反射结果，不做驼峰转下划线，因此子类字段名必须与表列名一致。
    // EN: Builds CREATE TABLE IF NOT EXISTS from the fields; names and types come straight from reflection with no camel-to-snake conversion, so subclass field names must match the column names.
    public String getCreateTableSQL() {
        StringBuilder sql = new StringBuilder("CREATE TABLE IF NOT EXISTS ");
        sql.append(getClass().getSimpleName().toLowerCase()).append(" (");
        Field[] fields = getClass().getDeclaredFields();
        for (Field field : fields) {
            field.setAccessible(true);
            String type = getSqlType(field.getType());
            sql.append(field.getName()).append(" ").append(type).append(", ");
        }
        sql.setLength(sql.length() - 2);
        sql.append(")");
        return sql.toString();
    }

    private String getSqlType(Class<?> type) {
        if (type == String.class)
            return " TEXT ";
        if (type == int.class || type == Integer.class)
            return "INT";
        if (type == long.class || type == Long.class)
            return "BIGINT";
        if (type == boolean.class || type == Boolean.class)
            return "BOOLEAN";
        return "TEXT";
    }
}
