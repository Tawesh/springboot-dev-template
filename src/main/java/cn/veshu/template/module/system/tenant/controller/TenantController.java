package cn.veshu.template.module.system.tenant.controller;

import cn.veshu.template.common.annotation.RequireRole;
import cn.veshu.template.common.api.PageResult;
import cn.veshu.template.common.api.Result;
import cn.veshu.template.module.system.tenant.dto.TenantCreateRequest;
import cn.veshu.template.module.system.tenant.dto.TenantQuery;
import cn.veshu.template.module.system.tenant.dto.TenantStatusRequest;
import cn.veshu.template.module.system.tenant.dto.TenantUpdateRequest;
import cn.veshu.template.module.system.tenant.service.TenantService;
import cn.veshu.template.module.system.tenant.vo.TenantVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 租户管理接口（仅 ADMIN）。
 */
@Tag(name = "03. 租户管理")
@RestController
@RequestMapping("/system/tenants")
@RequireRole("ADMIN")
@RequiredArgsConstructor
public class TenantController {

    private final TenantService tenantService;

    @Operation(summary = "分页查询租户")
    @GetMapping("/page")
    public Result<PageResult<TenantVO>> page(@Valid TenantQuery query) {
        return Result.ok(tenantService.page(query));
    }

    @Operation(summary = "查询租户详情")
    @GetMapping("/{id}")
    public Result<TenantVO> detail(@PathVariable Long id) {
        return Result.ok(tenantService.detail(id));
    }

    @Operation(summary = "创建租户")
    @PostMapping
    public Result<Long> create(@Valid @RequestBody TenantCreateRequest request) {
        return Result.ok(tenantService.create(request));
    }

    @Operation(summary = "更新租户")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody TenantUpdateRequest request) {
        tenantService.update(id, request);
        return Result.ok();
    }

    @Operation(summary = "修改租户状态")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody TenantStatusRequest request) {
        tenantService.updateStatus(id, request.getStatus());
        return Result.ok();
    }

    @Operation(summary = "删除租户（逻辑删除）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        tenantService.delete(id);
        return Result.ok();
    }
}
