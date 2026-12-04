plugins { `java-library` }
java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}
tasks.withType<JavaCompile>().configureEach {
    options.release.set(11)
    options.encoding = "UTF-8"
}
tasks.test { useJUnitPlatform() }
dependencies {
    testImplementation("org.junit.jupiter:junit-jupiter:5.13.4")
    testRuntimeOnly(files(rootProject.file("game-assets/src/main/assets")))
    testRuntimeOnly("org.jmonkeyengine:jme3-desktop:3.10.0-stable")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    implementation("com.github.rvandoosselaer:Blocks:fce42f49720158b2dce49e04d3ea57cb707b799d") { isTransitive = false }
    implementation("com.simsilica:sim-math:1.6.0")
    implementation("org.slf4j:slf4j-api:2.0.17")
    runtimeOnly("org.slf4j:slf4j-jdk14:2.0.17")
    runtimeOnly("com.fasterxml.jackson.dataformat:jackson-dataformat-yaml:2.23.0")
    implementation("com.simsilica:lemur:1.16.0") { exclude(group = "org.jmonkeyengine", module = "jme3-core") }
    api("org.jmonkeyengine:jme3-core:3.10.0-stable")
    implementation("org.jmonkeyengine:jme3-plugins-json:3.10.0-stable")
    implementation("org.jmonkeyengine:jme3-plugins-json-gson:3.10.0-stable")
    runtimeOnly("org.jmonkeyengine:jme3-jogg:3.10.0-stable")
    implementation("org.jmonkeyengine:jme3-effects:3.10.0-stable")
    implementation("org.jmonkeyengine:jme3-jbullet:3.10.0-stable")
    implementation("org.jmonkeyengine:jme3-networking:3.10.0-stable")
    implementation("org.jmonkeyengine:jme3-niftygui:3.10.0-stable")
    implementation("org.jmonkeyengine:jme3-plugins:3.10.0-stable")
    implementation("org.jmonkeyengine:jme3-terrain:3.10.0-stable")
    implementation("org.jmonkeyengine:jme3-saferallocator:3.10.0-stable")

    // Keep the SaferAlloc Java binding and all matching native artifacts on one version.
    constraints {
        val saferAllocVersion = "0.0.12"
        implementation("org.ngengine:saferalloc:$saferAllocVersion")
        for (target in listOf("windows-x86_64", "windows-aarch64", "linux-x86_64", "linux-aarch64",
                "macos-x86_64", "macos-aarch64", "android", "ios")) {
            runtimeOnly("org.ngengine:saferalloc-natives-$target:$saferAllocVersion")
        }
    }
    // SaferAlloc declares the bootstrap modules compileOnly, so supply them at runtime.
    val nativeBootstrapVersion = "0.1.5"
    runtimeOnly("org.jmonkeyengine:native-loader:$nativeBootstrapVersion")
    runtimeOnly("org.jmonkeyengine:native-os:$nativeBootstrapVersion")


}
