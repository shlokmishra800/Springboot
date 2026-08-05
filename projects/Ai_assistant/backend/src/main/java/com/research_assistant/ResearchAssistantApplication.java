package com.research_assistant;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

@SpringBootApplication
public class ResearchAssistantApplication {

	public static void main(String[] args) {
		loadDotEnv();
		SpringApplication.run(ResearchAssistantApplication.class, args);
	}

	private static void loadDotEnv() {
		Path path = Paths.get(".env");
		if (!Files.exists(path)) {
			path = Paths.get("../.env");
		}
		if (!Files.exists(path)) {
			path = Paths.get("../../.env");
		}
		if (!Files.exists(path)) {
			path = Paths.get("../../Hospital_Website/backend/.env");
		}
		if (Files.exists(path)) {
			try {
				List<String> lines = Files.readAllLines(path);
				for (String line : lines) {
					line = line.trim();
					if (line.isEmpty() || line.startsWith("#")) {
						continue;
					}
					int eqIdx = line.indexOf('=');
					if (eqIdx > 0) {
						String key = line.substring(0, eqIdx).trim();
						String val = line.substring(eqIdx + 1).trim();
						if (val.startsWith("\"") && val.endsWith("\"")) {
							val = val.substring(1, val.length() - 1);
						} else if (val.startsWith("'") && val.endsWith("'")) {
							val = val.substring(1, val.length() - 1);
						}
						if (System.getProperty(key) == null && System.getenv(key) == null) {
							System.setProperty(key, val);
						}
					}
				}
			} catch (IOException e) {
				System.err.println("Error reading .env file: " + e.getMessage());
			}
		}
	}
}

