plugins {
    id("dev.nx.gradle.project-graph") version("0.1.27")
}

allprojects {
    apply {
        plugin("dev.nx.gradle.project-graph")
    }
}