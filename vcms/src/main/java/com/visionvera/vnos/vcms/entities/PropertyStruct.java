package com.visionvera.vnos.vcms.entities;

import java.util.Arrays;

public class PropertyStruct {

    private String uid;

    private String[] instance_isa;

    private String instance_identifier;

    private String property_identifier;

    private String property_type;

    private String property_options;

    private String property_default;

    private String property_index;

    private String property_description;

    private String property_name;

    private String property_status;

    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String[] getInstance_isa() {
        return instance_isa;
    }

    public void setInstance_isa(String[] instance_isa) {
        this.instance_isa = instance_isa;
    }

    public String getInstance_identifier() {
        return instance_identifier;
    }

    public void setInstance_identifier(String instance_identifier) {
        this.instance_identifier = instance_identifier;
    }

    public String getProperty_identifier() {
        return property_identifier;
    }

    public void setProperty_identifier(String property_identifier) {
        this.property_identifier = property_identifier;
    }

    public String getProperty_type() {
        return property_type;
    }

    public void setProperty_type(String property_type) {
        this.property_type = property_type;
    }

    public String getProperty_options() {
        return property_options;
    }

    public void setProperty_options(String property_options) {
        this.property_options = property_options;
    }

    public String getProperty_default() {
        return property_default;
    }

    public void setProperty_default(String property_default) {
        this.property_default = property_default;
    }

    public String getProperty_index() {
        return property_index;
    }

    public void setProperty_index(String property_index) {
        this.property_index = property_index;
    }

    public String getProperty_description() {
        return property_description;
    }

    public void setProperty_description(String property_description) {
        this.property_description = property_description;
    }

    public String getProperty_name() {
        return property_name;
    }

    public void setProperty_name(String property_name) {
        this.property_name = property_name;
    }

    public String getProperty_status() {
        return property_status;
    }

    public void setProperty_status(String property_status) {
        this.property_status = property_status;
    }
    @Override
    public String toString() {
        return "PropertyStruct{" +
                "uid='" + uid + '\'' +
                ", instance_isa=" + Arrays.toString(instance_isa) +
                ", instance_identifier='" + instance_identifier + '\'' +
                ", property_identifier='" + property_identifier + '\'' +
                ", property_type='" + property_type + '\'' +
                ", property_options='" + property_options + '\'' +
                ", property_default='" + property_default + '\'' +
                ", property_index='" + property_index + '\'' +
                ", property_description='" + property_description + '\'' +
                ", property_name='" + property_name + '\'' +
                ", property_status='" + property_status + '\'' +
                '}';
    }
}
