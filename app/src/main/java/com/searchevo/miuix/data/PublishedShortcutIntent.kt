package com.searchevo.miuix.data

import android.content.Intent

internal fun Intent.bindToShortcutPublisher(packageName: String): Intent? {
    if (packageName.isBlank() || selector != null) return null
    if (component?.packageName?.let { it != packageName } == true) return null
    if (`package`?.let { it != packageName } == true) return null
    return setPackage(packageName)
}
