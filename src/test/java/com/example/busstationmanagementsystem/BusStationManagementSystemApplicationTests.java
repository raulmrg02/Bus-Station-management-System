package com.example.busstationmanagementsystem;

import com.example.busstationmanagementsystem.config.MemoryDataInitializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class BusStationManagementSystemApplicationTests {

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void contextLoads() {
        assertTrue(applicationContext.getBeansOfType(MemoryDataInitializer.class).containsKey("memoryDataInitializer"));
    }

}
