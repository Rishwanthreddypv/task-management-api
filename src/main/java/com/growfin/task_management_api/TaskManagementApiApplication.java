// DAY 2 - Modified for Mini Project 3
// Changes: Enable Spring Scheduling for background email jobs.
package com.growfin.task_management_api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
// DAY 2 - Transactional Outbox
@EnableScheduling
public class TaskManagementApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(TaskManagementApiApplication.class, args);
	}

}
