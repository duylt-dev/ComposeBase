package pion.tech.composebase.di

import android.content.Context
import org.junit.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.test.verify.definition
import org.koin.test.verify.injectedParameters
import org.koin.test.verify.verify
import pion.tech.composebase.feature.postdetail.PostDetailViewModel

/** Fails when a constructor parameter has no Koin definition, before the app crashes at runtime. */
@OptIn(KoinExperimentalAPI::class)
class AppModuleTest {

    @Test
    fun `every dependency is declared`() {
        appModule.verify(
            // Context comes from androidContext(); Boolean is NetworkConfig's flag, set from BuildConfig.
            extraTypes = listOf(Context::class, Boolean::class),
            injections = injectedParameters(definition<PostDetailViewModel>(Int::class)),
        )
    }
}
