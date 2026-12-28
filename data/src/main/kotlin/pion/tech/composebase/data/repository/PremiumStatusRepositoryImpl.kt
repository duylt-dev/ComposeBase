package pion.tech.composebase.data.repository

import com.pion.libads.adhelper.isAdPremiumFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import pion.tech.composebase.domain.repository.PremiumStatusRepository
import javax.inject.Inject

/**
 * The ads library keeps the flag. The app sets it with `setAdPremium` after a purchase, and at every start the library
 * clears it again unless `iap_id.json` in assets lists a product the user owns.
 */
internal class PremiumStatusRepositoryImpl @Inject constructor() : PremiumStatusRepository {

    /** The library throws until it is initialized, for example in a build without Firebase. */
    override fun observeIsPremium(): Flow<Boolean> = flow {
        emitAll(isAdPremiumFlow())
    }
        .catch { if (it is IllegalStateException) emit(false) else throw it }
        .distinctUntilChanged()
}
