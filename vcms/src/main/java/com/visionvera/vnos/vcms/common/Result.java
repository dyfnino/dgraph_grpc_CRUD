package com.visionvera.vnos.vcms.common;

public enum Result {

    OK(200, "ok"), // 成功
    CANCELLED(301, "CANCELLED"),
    UNKNOWN(302, "UNKNOWN"),
    INVALID_ARGUMENT(303, "INVALID_ARGUMENT"), // 非法参数
    DEADLINE_EXCEEDED(304, "DEADLINE_EXCEEDED"),
    NOT_FOUND(305, "NOT_FOUND"),
    ALREADY_EXISTS(306, "ALREADY_EXISTS"),
    PERMISSION_DENIED(307, "PERMISSION_DENIED"),
    RESOURCE_EXHAUSTED(308, "RESOURCE_EXHAUSTED"),
    FAILED_PRECONDITION(309, "FAILED_PRECONDITION"),
    ABORTED(310, "ABORTED"), // 查询语句错误
    OUT_OF_RANGE(311, "OUT_OF_RANGE"),
    UNIMPLEMENTED(312, "UNIMPLEMENTED"),
    INTERNAL(313, "INTERNAL"), // 数据库内部错误
    UNAVAILABLE(314, "UNAVAILABLE"), // 未知错误
    DATA_LOSS(315, "DATA_LOSS"), // 参数不全
    UNAUTHENTICATED(316, "UNAUTHENTICATED"), // 未知异常
    OPERATOR_NOT_DEFINE(317, "OPERATOR_NOT_DEFINE"), // 未定义操作命令
    RELATION_NOT_FOUND(318, "RELATION_NOT_FOUND"), // 模型关系不存在
    IDENDITIFIER_NOT_FOUND(319, "IDENDITIFIER_NOT_FOUND"), // 关系模型数据未添加
    INSTANCE_NOT_FOUND(320, "INSTANCE_NOT_FOUND"),
    UID_LIST_NOT_MATCH(321, "UID_LIST_NOT_MATCH"), // UID规则不匹配
    UPLOAD_FILE_FAILED(322, "UPLOAD_FILE_FAILED"),
    UPLOAD_ERROR_FILE_FAILED(323, "UPLOAD_ERROR_FILE_FAILED"),
    SCRIPT_NOT_FOUND(324, "SCRIPT_NOT_FOUND"), // 脚本不存在
    PARSE_RESULT_FAILED(325, "PARSE_RESULT_FAILED"), // DQL解析错误
    PARSE_DQL_FAILED(325, "PARSE_DQL_FAILED"),
    INVALID_MODEL(326, "INVALID_MODEL"), // 模型数据错误
    EDGE_MANAGER_ERROR(327, "EDGE_MANAGER_ERROR"),
    CONDITION_NOT_FOUND(328, "CONDITION_NOT_FOUND"), // 查询条件未添加
    FAILED(0, "FAILED"), // 失败
    ;

    private final Integer code;
    private final String message;

    private Result(Integer code, String message) {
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
