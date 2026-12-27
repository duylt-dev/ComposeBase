package pion.tech.composebase.mock

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pion.tech.composebase.domain.repository.PremiumRepository
import javax.inject.Singleton

/**
 * Repositories that still return sample data. `bundleRelease` fails until this module binds nothing.
 *
 * A developer moves a line to `DataModule.kt` once the real implementation exists.
 */
@Module
@InstallIn(SingletonComponent::class)
internal interface MockModule {
    @Binds
    @Singleton
    fun bindPremiumRepository(impl: MockPremiumRepository): PremiumRepository
}
