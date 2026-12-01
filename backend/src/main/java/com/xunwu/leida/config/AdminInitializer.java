package com.xunwu.leida.config;

import com.xunwu.leida.entity.User;
import com.xunwu.leida.mapper.UserMapper;
import com.xunwu.leida.security.PasswordUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 首次启动初始化管理员。
 * 配置 ADMIN_INIT_STUDENT_NO / ADMIN_INIT_PASSWORD 后,库里没有管理员时自动创建。
 */
@Component
public class AdminInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);

    private final UserMapper userMapper;

    @Value("${app.admin.init-student-no:}")
    private String initStudentNo;
    @Value("${app.admin.init-password:}")
    private String initPassword;
    @Value("${app.admin.init-name:管理员}")
    private String initName;
    @Value("${app.admin.init-contact:}")
    private String initContact;

    public AdminInitializer(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (initStudentNo == null || initStudentNo.isBlank()
                || initPassword == null || initPassword.isBlank()) {
            return;
        }
        if (userMapper.countAdmins() > 0) {
            return;
        }
        User existing = userMapper.findByStudentNo(initStudentNo.trim());
        if (existing != null) {
            userMapper.updateAdmin(existing.getId(), "admin", true);
            log.warn("已将已有账号 {} 提升为管理员（密码保持不变）", initStudentNo);
            return;
        }
        User admin = new User();
        admin.setStudentNo(initStudentNo.trim());
        admin.setName(initName);
        admin.setRole("admin");
        admin.setContact(initContact);
        admin.setStudentVerified(true);
        admin.setPasswordHash(PasswordUtil.hash(initPassword));
        userMapper.insert(admin);
        log.warn("已初始化管理员账号 {}，请尽快修改默认密码", initStudentNo);
    }
}
