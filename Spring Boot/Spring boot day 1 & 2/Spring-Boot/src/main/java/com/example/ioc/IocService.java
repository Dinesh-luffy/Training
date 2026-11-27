package com.example.ioc;

import org.springframework.stereotype.Service;

@Service
public class IocService {
    private static final String GREETING_MESSAGE = "Hello Service";

    public String hello1() {
        return GREETING_MESSAGE;
    }
}
