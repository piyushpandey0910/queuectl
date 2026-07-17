package com.queuectl.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "config")
public class ConfigEntity {

    @Id
    @Column(name = "key", nullable = false)
    private String key;

    @Column(name = "value", nullable = false)
    private String value;

    public ConfigEntity() {}

    public ConfigEntity(String key, String value) {
        this.key = key;
        this.value = value;
    }

    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }

    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }
}
