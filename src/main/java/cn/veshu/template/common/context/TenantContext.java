package cn.veshu.template.common.context;

import cn.veshu.template.common.constant.TenantConstants;

/**
 * 当前请求的租户上下文（ThreadLocal）。
 *
 * <p>认证拦截器按登录会话写入，登录接口按 tenantCode 解析后写入；未设置时默认归属内置默认租户。
 * MyBatis-Plus 租户插件读取该值自动拼接 tenant_id 条件。</p>
 */
public final class TenantContext {

    private static final ThreadLocal<Long> HOLDER = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(Long tenantId) {
        HOLDER.set(tenantId);
    }

    /** 当前线程租户 ID，未设置时返回 null */
    public static Long get() {
        return HOLDER.get();
    }

    /** 当前线程租户 ID，未设置时回退默认租户 */
    public static Long getTenantId() {
        Long tenantId = HOLDER.get();
        return tenantId == null ? TenantConstants.DEFAULT_TENANT_ID : tenantId;
    }

    public static void clear() {
        HOLDER.remove();
    }
}
