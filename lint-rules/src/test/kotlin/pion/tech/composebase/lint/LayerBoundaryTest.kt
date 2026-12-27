package pion.tech.composebase.lint

import dev.detekt.test.TestConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class LayerBoundaryTest {

    private fun count(from: String, import: String): Int = messages(
        LayerBoundary(TestConfig("rootPackage" to "com.app")),
        "package $from\nimport $import\nclass A",
    ).size

    @Test
    fun `domain depends on nothing else`() {
        assertEquals(1, count("com.app.domain.usecase", "com.app.data.remote.Api"))
        assertEquals(0, count("com.app.domain.usecase", "com.app.domain.model.Post"))
    }

    @Test
    fun `only di sees data`() {
        assertEquals(1, count("com.app.feature.posts", "com.app.data.cache.CacheConfig"))
        assertEquals(0, count("com.app.di", "com.app.data.cache.CacheConfig"))
    }

    @Test
    fun `a feature does not see another feature`() {
        assertEquals(1, count("com.app.feature.posts", "com.app.feature.settings.SettingsState"))
        assertEquals(0, count("com.app.feature.posts", "com.app.feature.posts.PostsState"))
        assertEquals(0, count("com.app.navigation", "com.app.feature.posts.PostsRoute"))
    }

    @Test
    fun `generated classes and libraries are allowed`() {
        assertEquals(0, count("com.app.feature.posts", "com.app.R"))
        assertEquals(0, count("com.app.feature.posts", "timber.log.Timber"))
    }

    @Test
    fun `a file outside the root package is reported`() {
        assertEquals(1, count("com.other.feature", "timber.log.Timber"))
        assertEquals(1, count("com.application", "timber.log.Timber"))
    }
}
