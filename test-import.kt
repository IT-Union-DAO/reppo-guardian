import dev.kord.core.entity.interaction.SubCommand

// This is a test to understand how Kord maps parameter names
fun debugParameterMapping(command: SubCommand) {
    println("=== DEBUG PARAMETER MAPPING ===")
    println("Command name: ${command.name}")
    println("Available user keys: ${command.users.keys}")
    println("Available string keys: ${command.strings.keys}")
    println("===============================")
}