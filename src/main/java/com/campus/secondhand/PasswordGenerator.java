
package com.campus.secondhand;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class PasswordGenerator {

    public static void main(String[] args) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        String password = "Merchant@123456";

        System.out.println("加密后的密码：");
        System.out.println(encoder.encode(password));
    }
}
