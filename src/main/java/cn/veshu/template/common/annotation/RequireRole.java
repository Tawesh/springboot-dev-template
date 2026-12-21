package cn.veshu.template.common.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 角色校验。可标注在 Controller 类或方法上。
 *
 * <pre>{@code
 * @RequireRole("ADMIN")
 * @RequireRole(value = {"ADMIN", "AUDITOR"}, requireAll = true)
 * }</pre>
 */
@Documented
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireRole {

    String[] value();

    /** true 表示必须同时具备全部角色，false 表示具备任意一个即可 */
    boolean requireAll() default false;
}
