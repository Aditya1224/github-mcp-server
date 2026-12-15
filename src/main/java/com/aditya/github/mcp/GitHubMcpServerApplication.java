package com.aditya.github.mcp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class GitHubMcpServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(GitHubMcpServerApplication.class, args);
    }
}