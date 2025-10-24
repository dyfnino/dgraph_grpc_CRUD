package com.visionvera.vnos.vcms.entities;

public class TypeStruct {

    private String uid;

    private String[] instance_isa;

    private String instance_identifier;

    private String type_identifier;

    private String[] type_extend;

    private PropertyStruct[] type_property;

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

    public String getType_identifier() {
        return type_identifier;
    }

    public void setType_identifier(String type_identifier) {
        this.type_identifier = type_identifier;
    }

    public String[] getType_extend() {
        return type_extend;
    }

    public void setType_extend(String[] type_extend) {
        this.type_extend = type_extend;
    }

    public PropertyStruct[] getType_property() {
        return type_property;
    }

    public void setType_property(PropertyStruct[] type_property) {
        this.type_property = type_property;
    }


}
