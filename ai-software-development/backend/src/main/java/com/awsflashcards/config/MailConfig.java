package com.awsflashcards.config;

import org.springframework.context.annotation.Configuration;

/**
 * Mail transport is auto-configured by Spring Boot from application-{profile}.yml.
 * JavaMailSender bean is created automatically when spring-boot-starter-mail is on the classpath.
 * Profile-specific properties route dev traffic to GreenMail and prod traffic to AWS SES SMTP.
 */
@Configuration
public class MailConfig {
}
