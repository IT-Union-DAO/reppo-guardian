package su.dunkan.reppo

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module as KoinModule
import org.koin.core.context.GlobalContext
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import org.koin.environmentProperties
import org.koin.fileProperties
import org.koin.logger.slf4jLogger
import org.koin.mp.KoinPlatform.getKoin
import su.dunkan._database.tables.SettingCodesTable
import su.dunkan.reppo.config.EnvironmentConfig
import su.dunkan.reppo.isApplicationReady


suspend fun main(args: Array<String>) = runApp();

suspend fun runApp() {
    GlobalContext.startKoin {
        slf4jLogger()
        environmentProperties()
        fileProperties("/app.properties")
        modules(
            module {
                singleOf(::EnvironmentConfig)
                // Add other single definitions here as needed
            }
        )
    }
    
    // Validate required environment variables
    val environmentConfig = getKoin().get<EnvironmentConfig>()
    environmentConfig.validateRequiredVariables()
    
    // Seed default settings
    SettingCodesTable.seedDefaultSettings()
    
    val discordProcessor = getKoin().get<su.dunkan.reppo.discord.DiscordClient>()
    discordProcessor.initClient()
    
    // Mark application as ready
    isApplicationReady.set(true)
}
