package cn.veshu.template.config;

import cn.veshu.template.common.context.TenantContext;
import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;

import java.util.Set;

/**
 * MyBatis-Plus 租户处理器：自动为租户表拼接 tenant_id 条件与插入值。
 *
 * <p>租户表本身（sys_tenant）为全局表，不参与租户隔离。</p>
 */
public class TenantLineHandlerImpl implements TenantLineHandler {

    private static final String TENANT_ID_COLUMN = "tenant_id";

    private static final Set<String> IGNORE_TABLES = Set.of("sys_tenant");

    @Override
    public Expression getTenantId() {
        return new LongValue(TenantContext.getTenantId());
    }

    @Override
    public String getTenantIdColumn() {
        return TENANT_ID_COLUMN;
    }

    @Override
    public boolean ignoreTable(String tableName) {
        if (tableName == null) {
            return false;
        }
        String normalized = tableName.replace("`", "").trim().toLowerCase();
        int dot = normalized.lastIndexOf('.');
        if (dot >= 0) {
            normalized = normalized.substring(dot + 1);
        }
        return IGNORE_TABLES.contains(normalized);
    }
}
