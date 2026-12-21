package cn.veshu.template.config;

import cn.veshu.template.common.context.UserContext;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 审计字段自动填充。
 */
@Component
public class AuditMetaObjectHandler implements MetaObjectHandler {

    /** 系统操作（定时任务、初始化数据）使用的用户 ID */
    public static final long SYSTEM_USER_ID = 0L;

    @Override
    public void insertFill(MetaObject metaObject) {
        LocalDateTime now = LocalDateTime.now();
        Long operatorId = operatorId();
        strictInsertFill(metaObject, "createTime", LocalDateTime.class, now);
        strictInsertFill(metaObject, "updateTime", LocalDateTime.class, now);
        strictInsertFill(metaObject, "createBy", Long.class, operatorId);
        strictInsertFill(metaObject, "updateBy", Long.class, operatorId);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        strictUpdateFill(metaObject, "updateTime", LocalDateTime.class, LocalDateTime.now());
        strictUpdateFill(metaObject, "updateBy", Long.class, operatorId());
    }

    private Long operatorId() {
        Long userId = UserContext.getUserId();
        return userId == null ? SYSTEM_USER_ID : userId;
    }
}
