package com.example.member_service;

import com.example.member_service.entity.Member;
import com.example.member_service.repository.MemberRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients
public class MemberServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(MemberServiceApplication.class, args);
	}

	@Bean
	CommandLineRunner start(MemberRepository repository) {
		return args -> {
			repository.save(new Member(null, "Amen", "amen@sesame.tn"));
			repository.save(new Member(null, "Ami Etudiant", "ami@sesame.tn"));
			repository.save(new Member(null, "Professeur", "rihab@sesame.tn"));
			System.out.println("Données de test pour les membres insérées avec succès !");
		};
	}
}