import xyz.jpenilla.resourcefactory.bukkit.BukkitPluginYaml
import xyz.jpenilla.resourcefactory.paper.PaperPluginYaml

plugins {
    id("java-library")
    alias(libs.plugins.paperweight.userdev)
    alias(libs.plugins.shadow)
    alias(libs.plugins.run.paper)
    alias(libs.plugins.resource.factory.paper)
}

repositories {
    mavenCentral()
}

dependencies {
    paperweight.paperDevBundle(libs.versions.paper.api.get())
}

paperPluginYaml {
    main = "net.usbwire.schedulertest.SchedulerTest"
    apiVersion = "26.4"
    load = BukkitPluginYaml.PluginLoadOrder.STARTUP

    dependencies {}
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

tasks {
    build {
        dependsOn(shadowJar)
    }

    runServer {
        // manually download chunky from github actions
        minecraftVersion(libs.versions.minecraft.get())
        jvmArgs("-Xms6G", "-Xmx6G", "-Dcom.mojang.eula.agree=true", "-Dpaper.disableMigrationDelay=true")
    }
}
