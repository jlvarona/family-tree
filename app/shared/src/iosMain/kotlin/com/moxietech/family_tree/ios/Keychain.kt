@file:OptIn(ExperimentalForeignApi::class)

package com.moxietech.family_tree.ios

import com.moxietech.family_tree.auth.SecretValues
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFTypeRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.create
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData
import platform.posix.memcpy

/**
 * FT-021: small string values as generic-password items in the iOS Keychain under one
 * [service], readable only on this device once it has been unlocked after a restart
 * (`AfterFirstUnlockThisDeviceOnly`: never synced to iCloud or restored onto another device).
 * Holds the persisted session (`SecretSessionStore`) and what the web keeps in sessionStorage
 * ([IosBridge]); nothing here is logged. Keychain items outlive an uninstall, so the app clears
 * the service on its first launch after an install ([clearAll]).
 */
internal class Keychain(private val service: String) : SecretValues {
    override fun get(name: String): String? = memScoped {
        val result = alloc<CFTypeRefVar>()
        val status = withQuery(name, kSecReturnData to kCFBooleanTrue, kSecMatchLimit to kSecMatchLimitOne) {
            SecItemCopyMatching(it, result.ptr)
        }
        // Missing (errSecItemNotFound) or unreadable (e.g. before the first unlock): absent.
        if (status == errSecSuccess) (CFBridgingRelease(result.value) as? NSData)?.toByteArray()?.decodeToString() else null
    }

    override fun put(name: String, value: String) {
        withQuery(name) { SecItemDelete(it) }
        val data = CFBridgingRetain(value.encodeToByteArray().toNSData())
        val status = try {
            withQuery(name, kSecValueData to data, kSecAttrAccessible to kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly) {
                SecItemAdd(it, null)
            }
        } finally {
            CFRelease(data)
        }
        check(status == errSecSuccess) { "Couldn't write the Keychain ($status)" }
    }

    override fun remove(name: String) {
        withQuery(name) { SecItemDelete(it) }
    }

    /** Removes every item of this service. */
    fun clearAll() {
        withQuery(account = null) { SecItemDelete(it) }
    }

    private fun <T> withQuery(account: String?, vararg extra: Pair<CFTypeRef?, CFTypeRef?>, block: (CFDictionaryRef?) -> T): T {
        val retained = listOfNotNull(CFBridgingRetain(service), account?.let { CFBridgingRetain(it) })
        val entries = buildList {
            add(kSecClass to kSecClassGenericPassword)
            add(kSecAttrService to retained[0])
            if (account != null) add(kSecAttrAccount to retained[1])
            addAll(extra)
        }
        val query = CFDictionaryCreateMutable(null, entries.size.convert(), kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr)
        try {
            entries.forEach { (key, value) -> CFDictionaryAddValue(query, key, value) }
            return block(query)
        } finally {
            CFRelease(query)
            retained.forEach { CFRelease(it) }
        }
    }
}

internal fun NSData.toByteArray(): ByteArray {
    val size = length.toInt()
    val out = ByteArray(size)
    if (size > 0) out.usePinned { memcpy(it.addressOf(0), bytes, length) }
    return out
}

internal fun ByteArray.toNSData(): NSData =
    if (isEmpty()) NSData() else usePinned { NSData.create(bytes = it.addressOf(0), length = size.convert()) }
