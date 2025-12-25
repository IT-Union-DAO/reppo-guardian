package su.dunkan.reppo

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.KoinApplication
import org.koin.core.annotation.Module
import org.koin.core.context.GlobalContext
import org.koin.dsl.includes
import org.koin.environmentProperties
import org.koin.fileProperties
import org.koin.ksp.generated.koinConfiguration
import org.koin.logger.slf4jLogger
import org.koin.mp.KoinPlatform.getKoin
import su.dunkan._database.tables.SettingCodesTable
import su.dunkan.reppo.config.EnvironmentConfig

@Module
@ComponentScan("su.dunkan.**")
@Configuration
class AppModule

@KoinApplication(modules = [AppModule::class])
object KoinUserApplication


suspend fun main(args: Array<String>) = runApp();

suspend fun runApp() {
    GlobalContext.startKoin {
        slf4jLogger()
        environmentProperties()
        fileProperties("/app.properties")
        includes(KoinUserApplication.koinConfiguration())
    }

    // Validate required environment variables
    val environmentConfig = getKoin().get<EnvironmentConfig>()
    environmentConfig.validateRequiredVariables()

    // Seed default settings
    SettingCodesTable.seedDefaultSettings()

    val discordProcessor = getKoin().get<su.dunkan.reppo.discord.DiscordClient>()
    discordProcessor.initClient()
}
