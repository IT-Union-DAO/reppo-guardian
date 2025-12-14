package su.dunkan.reppo

import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.server.application.*
import io.ktor.server.netty.*
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.KoinApplication
import org.koin.core.annotation.Module
import org.koin.dsl.includes
import org.koin.ksp.generated.koinConfiguration
import org.koin.ktor.plugin.Koin
import org.koin.logger.slf4jLogger
import su.dunkan.su.dunkan.reppo.configureSerialization


@Module
@ComponentScan("su.dunkan.reppo**")
@Configuration
class AppModule

@KoinApplication(modules = [AppModule::class])
object KoinUserApplication

private val logger = KotlinLogging.logger {}

fun main(args: Array<String>) = EngineMain.main(args);

fun Application.module() {
    install(Koin) {
        slf4jLogger()
        includes(KoinUserApplication.koinConfiguration())
    }
    configureSerialization()
//    configureRouting()
}
