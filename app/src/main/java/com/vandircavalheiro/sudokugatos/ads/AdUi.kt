package com.vandircavalheiro.sudokugatos.ads

import android.app.Activity
import android.widget.Toast
import androidx.compose.runtime.staticCompositionLocalOf
import com.vandircavalheiro.sudokugatos.R

val LocalAdManager = staticCompositionLocalOf<AdManager?> { null }

/** Mostra o anúncio recompensado e, em qualquer falha, uma mensagem amigável sem afetar o jogo. */
fun AdManager.watchRewarded(activity: Activity, placement: RewardedPlacement, onRewarded: () -> Unit) {
    showRewarded(activity, placement, onRewarded) { failure ->
        val message = when (failure) {
            RewardedFailure.LIMIT_REACHED -> R.string.ad_limit_reached
            RewardedFailure.NOT_COMPLETED -> R.string.ad_not_completed
            RewardedFailure.UNAVAILABLE, RewardedFailure.FAILED -> R.string.ad_unavailable
        }
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
    }
}
