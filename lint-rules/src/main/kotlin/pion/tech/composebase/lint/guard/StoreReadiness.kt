package pion.tech.composebase.lint.guard

/** What is fine while prototyping and must be gone before a build goes to the store. */
class StoreReadiness(private val project: ProjectFiles) {

    fun problems(): List<String> = mocks() + draftTexts() + placeholders()

    private fun mocks(): List<String> = project.sources("kt")
        .filter { project.path(it).startsWith("mock/") && BINDING.containsMatchIn(it.readText()) }
        .flatMap { file -> BOUND_TYPE.findAll(file.readText()).map { it.groupValues[1] } }
        .map { "$it still uses mock data. Implement it in :data and remove it from MockModule." }

    private fun draftTexts(): List<String> = project.sources("xml")
        .filter { it.name == "strings_draft.xml" }
        .flatMap { file -> DRAFT.findAll(file.readText()).map { it.groupValues[1] } }
        .map { "String `$it` is a draft. Move it to strings.xml and translate it into every language." }

    private fun placeholders(): List<String> = project.sources("kt", "kts")
        .filter { file -> PLACEHOLDERS.any { it in file.readText() } }
        .map { "${project.path(it)}: still has a sample address (${PLACEHOLDERS.joinToString()})." }

    private companion object {
        val BINDING = Regex("""@(Binds|Provides)\b""")
        val BOUND_TYPE = Regex("""@(?:Binds|Provides)[\s\S]*?\)\s*:\s*(\w+)""")
        val DRAFT = Regex("""<string name="([^"]+)"""")
        val PLACEHOLDERS = listOf("https://example.com", "jsonplaceholder.typicode.com")
    }
}
