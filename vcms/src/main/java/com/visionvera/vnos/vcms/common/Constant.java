package com.visionvera.vnos.vcms.common;

public enum Constant {
    SOURCE_TYPE(1, "SOURCE_TYPE"),
    TARGET_TYPE(2, "TARGET_TYPE"),
    RELATION(3, "relation");

    private final Integer code;
    private final String message;

    private Constant(Integer code, String message) {
        this.code = code;
        this.message = message;
    }

    public Integer getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
