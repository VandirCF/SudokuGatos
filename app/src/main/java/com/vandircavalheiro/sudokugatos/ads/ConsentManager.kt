package com.vandircavalheiro.sudokugatos.ads

import android.app.Activity
import android.content.Context
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Consentimento de privacidade via UMP (LGPD/GDPR, B8.3). Os anúncios só são inicializados depois que
 * [gatherConsent] informa que é permitido solicitá-los.
 */
@Singleton
class ConsentManager @Inject constructor() {
    private var consentInformation: ConsentInformation? = null

    /** Menor de 13 anos (pergunta de idade): o formulário de consentimento trata o usuário como menor. */
    @Volatile
    var underAgeOfConsent: Boolean = false

    fun canRequestAds(): Boolean = consentInformation?.canRequestAds() == true

    /** Verdadeiro quando a região exige oferecer ao jogador a revisão das escolhas de privacidade. */
    fun privacyOptionsRequired(): Boolean =
        consentInformation?.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    fun gatherConsent(activity: Activity, onComplete: (canRequestAds: Boolean) -> Unit) {
        val info = UserMessagingPlatform.getConsentInformation(activity)
        consentInformation = info
        info.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().setTagForUnderAgeOfConsent(underAgeOfConsent).build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                    onComplete(info.canRequestAds())
                }
            },
            { onComplete(info.canRequestAds()) }
        )
    }

    fun showPrivacyOptions(activity: Activity, onDone: () -> Unit = {}) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { onDone() }
    }

    /** Somente debug: apaga o consentimento salvo para repetir o fluxo. */
    fun debugReset(context: Context) {
        UserMessagingPlatform.getConsentInformation(context).reset()
    }
}
