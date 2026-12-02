package com.snow.trade.user.controller;

import com.snow.trade.common.ApiResult;
import com.snow.trade.common.UserContext;
import com.snow.trade.user.entity.Favorite;
import com.snow.trade.user.repo.FavoriteRepository;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * UC-05 收藏商品。
 */
@RestController
@RequestMapping("/api/user/favorites")
public class FavoriteController {

    private final FavoriteRepository favorites;

    public FavoriteController(FavoriteRepository favorites) {
        this.favorites = favorites;
    }

    @GetMapping
    public ApiResult<List<Long>> list() {
        return ApiResult.ok(favorites.findByUserIdOrderByIdDesc(UserContext.requireUserId())
                .stream().map(Favorite::getProductId).toList());
    }

    @PostMapping("/{productId}")
    public ApiResult<Void> add(@PathVariable Long productId) {
        Long userId = UserContext.requireUserId();
        if (favorites.findByUserIdAndProductId(userId, productId).isEmpty()) {
            Favorite f = new Favorite();
            f.setUserId(userId);
            f.setProductId(productId);
            favorites.save(f);
        }
        return ApiResult.ok();
    }

    @DeleteMapping("/{productId}")
    public ApiResult<Void> remove(@PathVariable Long productId) {
        favorites.deleteByUserIdAndProductId(UserContext.requireUserId(), productId);
        return ApiResult.ok();
    }
}
