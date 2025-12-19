plugins {
	kotlin("jvm") version "2.2.21"
	kotlin("plugin.spring") version "2.2.21"
	id("org.springframework.boot") version "4.0.0"
	id("io.spring.dependency-management") version "1.1.7"
}

group = "com.game"
version = "0.0.1-SNAPSHOT"
description = "Demo project for Spring Boot"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(21)
	}
}

repositories {
	mavenCentral()
}

dependencies {
	implementation("org.springframework.boot:spring-boot-starter-actuator")
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	implementation("org.springframework.boot:spring-boot-starter-websocket")
	implementation("org.jetbrains.kotlin:kotlin-reflect")
	implementation("tools.jackson.module:jackson-module-kotlin")
	developmentOnly("org.springframework.boot:spring-boot-devtools")
	testImplementation("org.springframework.boot:spring-boot-starter-actuator-test")
	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
	testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin {
	compilerOptions {
		freeCompilerArgs.addAll("-Xjsr305=strict", "-Xannotation-default-target=param-property")
	}
}

tasks.withType<Test> {
	useJUnitPlatform()
}

val buildFrontend by tasks.registering {
	doLast {
		val pnpmExecutable = findPnpmExecutable()
		val frontendDir = file("${projectDir}/frontend")
		val resultPath = file("${projectDir}/src/main/resources/static")

		println("Using pnpm at: $pnpmExecutable")

		// Install JS packages in the Vue project
		val installProcess = ProcessBuilder(pnpmExecutable, "install")
			.directory(frontendDir)
			.inheritIO()
			.start()
		if (installProcess.waitFor() != 0) {
			throw GradleException("pnpm install failed")
		}

		// Build the Vue frontend
		val buildProcess = ProcessBuilder(pnpmExecutable, "run", "build")
			.directory(frontendDir)
			.inheritIO()
			.start()
		if (buildProcess.waitFor() != 0) {
			throw GradleException("pnpm build failed")
		}

		// Delete any existing static directory in the Spring project
		delete(resultPath)

		// Copy dist folder from Vue project to Spring static resources
		copy {
			from("${projectDir}/frontend/dist")
			into(resultPath)
		}
	}
}

// Helper function to find pnpm executable across different environments
fun findPnpmExecutable(): String {
	val pnpmPaths = listOf(
		"/opt/homebrew/bin/pnpm",  // macOS Homebrew (Apple Silicon)
		"/usr/local/bin/pnpm",     // macOS Homebrew (Intel) or Linux
		"/usr/bin/pnpm",           // Linux/Docker
		"pnpm"                     // Windows or if pnpm is in PATH
	)

	for (path in pnpmPaths) {
		try {
			val process = ProcessBuilder(path, "--version")
				.start()
			val exitCode = process.waitFor()
			if (exitCode == 0) {
				return path
			}
		} catch (e: Exception) {
			// Continue to next path
		}
	}

	// Fallback - let the system find pnpm
	return "pnpm"
}

tasks.named("compileKotlin") {
	dependsOn("buildFrontend")
}
