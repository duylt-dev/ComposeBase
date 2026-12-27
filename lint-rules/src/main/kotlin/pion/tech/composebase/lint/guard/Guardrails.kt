package pion.tech.composebase.lint.guard

import java.io.File

/** What detekt cannot see: switched-off rules, missing tests, secrets, permissions. One message per problem. */
class Guardrails(private val project: ProjectFiles) {

    fun problems(): List<String> =
        suppressions() + skippedTests() + missingTests() + secrets() + permissions() + dataLoss()

    /** Any mention counts, so an import alias or `"detekt:all"` does not get through. */
    private fun suppressions(): List<String> {
        val allowed = project.allowlist("config/suppress-allowlist.txt")
        return project.sources("kt", "kts", "xml")
            .filter { SUPPRESSION.containsMatchIn(it.readText()) }
            .map(project::path)
            .filterNot(allowed::contains)
            .map { "$it: switches a check off. Fix the code, or a developer adds the file to suppress-allowlist.txt." }
    }

    private fun skippedTests(): List<String> = project.tests()
        .filter { IGNORED_TEST.containsMatchIn(it.readText()) }
        .map { "${project.path(it)}: @Ignore skips a test. Fix the test or the code." }

    private fun missingTests(): List<String> {
        val tested = project.tests().filter { TEST_FUNCTION.containsMatchIn(it.readText()) }.map { it.name }.toSet()
        return project.sources("kt")
            .filter { it.name.endsWith("ViewModel.kt") && "/feature/" in project.path(it) }
            .filterNot { "${it.nameWithoutExtension}Test.kt" in tested }
            .map { "${project.path(it)}: add ${it.nameWithoutExtension}Test.kt with at least one @Test." }
    }

    private fun secrets(): List<String> = project.textFiles().flatMap { file ->
        file.readLines().mapIndexedNotNull { index, line ->
            "${project.path(file)}:${index + 1}: looks like a key or password. Keep it out of git."
                .takeIf { SECRETS.any { secret -> secret.containsMatchIn(line) } }
        }
    }

    private fun permissions(): List<String> {
        val allowed = project.allowlist("config/permission-allowlist.txt")
        return project.sources("xml").filter { it.name == "AndroidManifest.xml" }.flatMap { file ->
            PERMISSION.findAll(file.readText()).map { it.groupValues[1] }.filterNot(allowed::contains)
                .map { "${project.path(file)}: $it needs a developer's approval in permission-allowlist.txt." }
        }
    }

    private fun dataLoss(): List<String> = project.sources("kt")
        .filter { "fallbackToDestructiveMigration" in it.readText() }
        .map { "${project.path(it)}: deletes the user's data on update. Write a Room migration." }

    private companion object {
        val SUPPRESSION = Regex("""\bSuppress(Lint|Warnings)?\b|tools:ignore""")
        val IGNORED_TEST = Regex("""@(org\.junit\.)?Ignore\b""")
        val TEST_FUNCTION = Regex("""@Test\b""")
        val PERMISSION = Regex("""<uses-permission[^>]*?android:name="([^"]+)"""")
        val SECRETS = listOf(
            Regex("""AIza[0-9A-Za-z_-]{35}|AKIA[0-9A-Z]{16}|gh[pousr]_[0-9A-Za-z]{36}|github_pat_\w{20,}"""),
            Regex("""sk[-_](live|test|ant|proj)[-_][0-9A-Za-z_-]{16,}|xox[abps]-[0-9A-Za-z-]{10,}"""),
            Regex("""-----BEGIN [A-Z ]*PRIVATE KEY-----|eyJ[\w-]{15,}\.eyJ[\w-]{15,}"""),
            Regex("""(?i)(api_?key|secret|passw(or)?d|token)\w*\W{1,4}(String\s*=\s*)?\\?"[\w./+=-]{12,}\\?""""),
            Regex("""(?i)name="\w*(api_?key|secret|passw(or)?d|token)\w*"[^>]*>[^<\s@]{12,}<"""),
            Regex("""(?i)^\s*\w*(api_?key|secret|passw(or)?d|token)\w*\s*=\s*[\w./+=-]{12,}\s*$"""),
        )
    }
}

/** The files the checks read. Build output is never one of them. */
class ProjectFiles(private val root: File) {
    private val files: List<File> = root.walkTopDown()
        .onEnter { it == root || (it.name !in SKIPPED && !it.name.startsWith(".")) }
        .filter(File::isFile)
        .toList()

    fun path(file: File): String = file.relativeTo(root).invariantSeparatorsPath

    fun sources(vararg extensions: String): List<File> =
        files.filter { it.extension in extensions && !isLintModule(it) && !isTest(it) }

    fun tests(): List<File> = files.filter { it.extension == "kt" && isTest(it) && !isLintModule(it) }

    fun textFiles(): List<File> = files.filter { it.extension in TEXT && !isLintModule(it) && it.name !in LOCAL }

    /** One entry per line; `#` starts a comment. */
    fun allowlist(path: String): Set<String> = File(root, path).takeIf(File::exists)?.readLines().orEmpty()
        .map(String::trim).filter { it.isNotEmpty() && !it.startsWith("#") }.toSet()

    fun read(path: String): String = File(root, path).takeIf(File::exists)?.readText().orEmpty()

    /** Its rules and tests contain the forbidden patterns as text. */
    private fun isLintModule(file: File) = path(file).startsWith("lint-rules/")

    private fun isTest(file: File) = "/src/test/" in path(file) || "/src/androidTest/" in path(file)

    private companion object {
        val SKIPPED = setOf("build", "plans", "schemas")
        val TEXT = setOf("kt", "kts", "xml", "json", "properties", "yml", "md", "toml", "txt", "sh")

        /** Ignored by git, so what they hold is not published. */
        val LOCAL = setOf("local.properties", "keystore.properties", "secrets.properties", "google-services.json")
    }
}
