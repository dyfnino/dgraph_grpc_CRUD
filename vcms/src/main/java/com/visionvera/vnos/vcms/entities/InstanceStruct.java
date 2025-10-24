package com.visionvera.vnos.vcms.entities;

public class InstanceStruct {

    private   String uid;

    private  String[] instance_isa;

    private  String instance_identifier;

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
}
