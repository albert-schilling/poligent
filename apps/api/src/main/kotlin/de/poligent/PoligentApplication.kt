package de.poligent

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class PoligentApplication

fun main(args: Array<String>) {
    runApplication<PoligentApplication>(*args)
}
