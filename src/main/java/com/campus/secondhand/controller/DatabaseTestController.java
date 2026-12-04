package com.campus.secondhand.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

@RestController
public class DatabaseTestController {

    private final DataSource dataSource;

    public DatabaseTestController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping("/test/db")
    public String testDatabase() {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT DATABASE()")) {

            if (resultSet.next()) {
                return "数据库连接成功！当前数据库：" + resultSet.getString(1);
            }

            return "数据库连接成功，但没有获取到数据库名称。";

        } catch (Exception e) {
            return "数据库连接失败：" + e.getMessage();
        }
    }
}

