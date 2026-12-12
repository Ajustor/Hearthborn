plugins {
	id("net.fabricmc.fabric-loom") version "1.18.3"
	`maven-publish`
}

version = "${property("mod_version")}+${property("minecraft_version")}"
group = property("maven_group").toString()

base {
	archivesName = property("archives_base_name").toString()
}

loom {
	splitEnvironmentSourceSets()

	mods {
		register("hearthborn") {
			sourceSet(sourceSets["main"])
			sourceSet(sourceSets["client"])
		}
	}
}

// Tests client en jeu (./gradlew runClientGameTest) : ils ouvrent un monde et vérifient ce que voit le client.
fabricApi {
	configureTests {
		createSourceSet = true
		modId = "hearthborn-gametest"
		enableGameTests = false
		enableClientGameTests = true
		eula = true
	}
}

repositories {
	maven("https://maven.terraformersmc.com/releases/") { name = "TerraformersMC" }
}

dependencies {
	minecraft("com.mojang:minecraft:${property("minecraft_version")}")
	implementation("net.fabricmc:fabric-loader:${property("loader_version")}")
	implementation("net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")

	// Mod Menu n'est pas requis : son entrée (client/config/ModMenuIntegration) n'est chargée que s'il est là.
	"clientCompileOnly"("com.terraformersmc:modmenu:${property("modmenu_version")}")

	testImplementation(platform("org.junit:junit-bom:5.13.4"))
	testImplementation("org.junit.jupiter:junit-jupiter")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

val minecraftCompat = property("minecraft_compat").toString()
tasks.processResources {
	val props = mapOf("version" to version.toString(), "minecraft" to minecraftCompat)
	inputs.properties(props)
	filesMatching("fabric.mod.json") { expand(props) }
}

tasks.withType<JavaCompile>().configureEach {
	options.release = 25
	options.encoding = "UTF-8"
}

java {
	withSourcesJar()
	sourceCompatibility = JavaVersion.VERSION_25
	targetCompatibility = JavaVersion.VERSION_25
}

tasks.test {
	useJUnitPlatform()
	testLogging {
		events("failed")
		exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
	}
}

// L'API publique, seule, pour compiler un mod compagnon : les paquets api, genetics (Java pur) et client.api.
// À l'exécution, c'est le mod complet qui la fournit.
val apiVersion = "${property("api_version")}+${property("minecraft_version")}"
val apiPackages = listOf("com/ajustor/hearthborn/api/**", "com/ajustor/hearthborn/genetics/**",
	"com/ajustor/hearthborn/client/api/**")
val apiJar by tasks.registering(Jar::class) {
	archiveBaseName = "hearthborn-api"
	archiveVersion = apiVersion
	from(sourceSets["main"].output) { include(apiPackages) }
	from(sourceSets["client"].output) { include(apiPackages) }
	from("LICENSE")
}
val apiSourcesJar by tasks.registering(Jar::class) {
	archiveBaseName = "hearthborn-api"
	archiveVersion = apiVersion
	archiveClassifier = "sources"
	from(sourceSets["main"].allJava) { include(apiPackages) }
	from(sourceSets["client"].allJava) { include(apiPackages) }
	from("LICENSE")
}
tasks.assemble { dependsOn(apiJar, apiSourcesJar) }

// Pour les mods compagnons en développement (Mushoku, MineCities) : ./gradlew publishToMavenLocal.
// À chaque release, le workflow publie aussi sur GitHub Packages (voir .github/workflows/release.yml).
publishing {
	publications {
		create<MavenPublication>("mavenJava") {
			artifactId = property("archives_base_name").toString()
			from(components["java"])
		}
		create<MavenPublication>("api") {
			artifactId = "hearthborn-api"
			version = apiVersion
			artifact(apiJar)
			artifact(apiSourcesJar)
		}
	}
	repositories {
		val token = System.getenv("GITHUB_TOKEN")
		if (token != null) {
			maven("https://maven.pkg.github.com/Ajustor/Hearthborn") {
				name = "GitHubPackages"
				credentials {
					username = System.getenv("GITHUB_ACTOR")
					password = token
				}
			}
		}
	}
}
