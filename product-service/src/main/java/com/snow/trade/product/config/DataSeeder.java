package com.snow.trade.product.config;

import com.snow.trade.product.entity.Product;
import com.snow.trade.product.repo.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 首次启动写入演示商品，便于前端联调；已存在商品时不再重复写入。
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final ProductRepository products;

    public DataSeeder(ProductRepository products) {
        this.products = products;
    }

    @Override
    public void run(String... args) {
        if (products.count() > 0) {
            return;
        }
        seed("索尼 WH-1000XM4 头戴式降噪耳机", "自用一年，配件齐全，有购买凭证。", "数码", "899.00", 2, 1, 1, 1, true);
        seed("Kindle Paperwhite 4 8G 电子书阅读器", "仅拆封使用过几次，屏幕无划痕。", "数码", "459.00", 2, 1, 3, 1, true);
        seed("宜家 MARKUS 人体工学办公椅", "公司搬迁处理，坐垫无破损。", "家居", "399.00", 3, 1, 2, 1, false);
        seed("罗技 MX Master 3 无线鼠标", "功能正常，附原装接收器。", "数码", "329.00", 2, 1, 1, 0, false);
        seed("三体全集（典藏版）", "九成新，无笔记。", "图书", "69.00", 2, 0, 1, 1, false);
        seed("优衣库轻型羽绒服 男 L 码", "穿过两次，无污渍。", "服饰", "159.00", 2, 0, 1, 0, false);
        seed("小米空气净化器 3", "滤芯刚换，功能正常。", "家电", "259.00", 3, 1, 2, 1, false);
        seed("戴森 V8 无绳吸尘器", "电池健康，配件齐全。", "家电", "1099.00", 2, 1, 1, 3, false);
    }

    private void seed(String title, String desc, String category, String price, Integer condition,
                      Integer type, Integer stock, Integer status, boolean traceable) {
        Product p = new Product();
        p.setSellerId(type == 1 ? 3L : 4L);
        p.setTitle(title);
        p.setDescription(desc);
        p.setCategory(category);
        p.setPrice(new BigDecimal(price));
        p.setItemCondition(condition);
        p.setType(type);
        p.setStock(stock);
        p.setStatus(status);
        p.setTraceable(traceable);
        if (status == 3) {
            p.setRejectReason("缺少购买凭证，请补充后重新提交");
        }
        products.save(p);
    }
}
