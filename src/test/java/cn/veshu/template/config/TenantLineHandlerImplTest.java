package cn.veshu.template.config;

import cn.veshu.template.common.context.TenantContext;
import net.sf.jsqlparser.expression.LongValue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TenantLineHandlerImplTest {

    private final TenantLineHandlerImpl handler = new TenantLineHandlerImpl();

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void shouldUseDefaultTenantWhenContextAbsent() {
        assertFalse(handler.ignoreTable("sys_user"));
        assertEquals(1L, ((LongValue) handler.getTenantId()).getValue());
        assertEquals("tenant_id", handler.getTenantIdColumn());
    }

    @Test
    void shouldUseContextTenantId() {
        TenantContext.set(88L);
        assertEquals(88L, ((LongValue) handler.getTenantId()).getValue());
    }

    @Test
    void shouldIgnoreTenantTableOnly() {
        assertTrue(handler.ignoreTable("sys_tenant"));
        assertTrue(handler.ignoreTable("`sys_tenant`"));
        assertFalse(handler.ignoreTable("sys_file"));
        assertFalse(handler.ignoreTable("t_order"));
    }
}
