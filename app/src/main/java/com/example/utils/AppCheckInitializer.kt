package com.example.utils

import android.content.Context
import android.content.Intent
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptchaenterprise.RecaptchaEnterpriseAppCheckProviderFactory
import com.google.firebase.initialize

fun configureAppCheck(context: Context, intent: Intent? = null) {
    Firebase.initialize(context)
    if (BuildConfig.DEBUG) {
        val prefs = context.getSharedPreferences(
            "com.google.firebase.appcheck.debug.store",
            Context.MODE_PRIVATE
        )
        val debugToken = intent?.getStringExtra("FIREBASE_APPCHECK_DEBUG_TOKEN")
        if (!debugToken.isNullOrBlank()) {
            prefs.edit()
                .putString("com.google.firebase.appcheck.debug.DEBUG_SECRET", debugToken)
                .commit()
        }
        Firebase.appCheck.installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance()
        )
    } else {
        val resId = context.resources.getIdentifier("recaptcha_site_key", "string", context.packageName)
        val siteKey = if (resId != 0) context.getString(resId) else ""
        if (siteKey.isNotBlank()) {
            Firebase.appCheck.installAppCheckProviderFactory(
                RecaptchaEnterpriseAppCheckProviderFactory.getInstance(siteKey)
            )
        }
    }
}
