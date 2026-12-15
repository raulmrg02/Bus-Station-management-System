package com.example.busstationmanagementsystem;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("memory")
class MemoryCrudWorkflowTests extends AbstractCrudWorkflowTests {
}