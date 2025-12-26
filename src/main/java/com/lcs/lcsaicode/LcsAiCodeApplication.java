package com.lcs.lcsaicode;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

@SpringBootApplication
@EnableAspectJAutoProxy(exposeProxy = true)
@MapperScan("com.lcs.lcsaicode.mapper")
public class LcsAiCodeApplication {
    public static void main(String[] args) {
        SpringApplication.run(LcsAiCodeApplication.class, args);
    }

}
