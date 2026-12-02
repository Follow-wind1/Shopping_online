package com.snow.trade.user.config;

import com.snow.trade.user.entity.Address;
import com.snow.trade.user.entity.User;
import com.snow.trade.user.repo.AddressRepository;
import com.snow.trade.user.repo.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 首次启动写入演示账号：管理员、客服、两个普通用户。
 * 密码统一为 123456，便于演示与测试。
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository users;
    private final AddressRepository addresses;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public DataSeeder(UserRepository users, AddressRepository addresses) {
        this.users = users;
        this.addresses = addresses;
    }

    @Override
    public void run(String... args) {
        if (users.count() > 0) {
            return;
        }
        create("admin", "平台管理员", 3);
        create("kefu", "客服小王", 2);
        User seller = create("seller01", "数码小铺", 1);
        User buyer = create("buyer01", "小明", 0);
        create("seller02", "旧书摊", 1);

        Address a = new Address();
        a.setUserId(buyer.getId());
        a.setReceiver("小明");
        a.setPhone("13800001111");
        a.setRegion("浙江省杭州市西湖区");
        a.setDetail("文一西路 969 号 3 幢 501");
        a.setIsDefault(true);
        addresses.save(a);

        Address b = new Address();
        b.setUserId(seller.getId());
        b.setReceiver("数码小铺");
        b.setPhone("13800002222");
        b.setRegion("广东省深圳市南山区");
        b.setDetail("科技园南区 8 号 2 楼");
        b.setIsDefault(true);
        addresses.save(b);

        log.info("演示账号已创建：admin / kefu / seller01 / seller02 / buyer01，密码均为 123456");
    }

    private User create(String username, String nickname, int role) {
        User u = new User();
        u.setUsername(username);
        u.setPasswordHash(encoder.encode("123456"));
        u.setNickname(nickname);
        u.setPhone("1380000" + String.format("%04d", users.count() + 1));
        u.setRole(role);
        u.setStatus(0);
        return users.save(u);
    }
}
