package com.campus.secondhand;


import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class PasswordHashGenerator {

    public static void main(String[] args) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        String password = "User@123456";
        String encodedPassword = encoder.encode(password);

        System.out.println("新密码：User@123456");
        System.out.println("加密结果：" + encodedPassword);
    }
}
