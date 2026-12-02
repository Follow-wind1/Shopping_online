package com.snow.trade.user.controller;

import com.snow.trade.common.ApiResult;
import com.snow.trade.common.BizException;
import com.snow.trade.common.UserContext;
import com.snow.trade.user.dto.Dtos;
import com.snow.trade.user.entity.Address;
import com.snow.trade.user.repo.AddressRepository;
import jakarta.validation.Valid;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * UC-19 的一部分：收货地址簿维护。
 */
@RestController
@RequestMapping("/api/user/addresses")
public class AddressController {

    private final AddressRepository addresses;

    public AddressController(AddressRepository addresses) {
        this.addresses = addresses;
    }

    @GetMapping
    public ApiResult<List<Address>> list() {
        return ApiResult.ok(addresses.findByUserIdOrderByIdDesc(UserContext.requireUserId()));
    }

    @PostMapping
    @Transactional
    public ApiResult<Address> create(@Valid @RequestBody Dtos.AddressReq req) {
        Long userId = UserContext.requireUserId();
        Address a = new Address();
        a.setUserId(userId);
        apply(a, req);
        if (addresses.countByUserId(userId) == 0) {
            a.setIsDefault(true);
        }
        if (Boolean.TRUE.equals(a.getIsDefault())) {
            clearOthers(userId);
        }
        return ApiResult.ok(addresses.save(a));
    }

    @PutMapping("/{id}")
    @Transactional
    public ApiResult<Address> update(@PathVariable Long id, @Valid @RequestBody Dtos.AddressReq req) {
        Long userId = UserContext.requireUserId();
        Address a = addresses.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new BizException("地址不存在"));
        apply(a, req);
        if (Boolean.TRUE.equals(a.getIsDefault())) {
            clearOthers(userId);
        }
        return ApiResult.ok(addresses.save(a));
    }

    @DeleteMapping("/{id}")
    public ApiResult<Void> delete(@PathVariable Long id) {
        Long userId = UserContext.requireUserId();
        Address a = addresses.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new BizException("地址不存在"));
        addresses.delete(a);
        return ApiResult.ok();
    }

    private void apply(Address a, Dtos.AddressReq req) {
        a.setReceiver(req.receiver());
        a.setPhone(req.phone());
        a.setRegion(req.region());
        a.setDetail(req.detail());
        a.setIsDefault(Boolean.TRUE.equals(req.isDefault()));
    }

    private void clearOthers(Long userId) {
        addresses.findByUserIdAndIsDefaultTrue(userId).forEach(old -> {
            old.setIsDefault(false);
            addresses.save(old);
        });
    }
}
