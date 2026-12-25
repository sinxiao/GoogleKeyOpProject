package com.example.kingview.demo.writesnimei.bean;

import java.lang.reflect.Field;

public abstract class BaseEntity {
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
