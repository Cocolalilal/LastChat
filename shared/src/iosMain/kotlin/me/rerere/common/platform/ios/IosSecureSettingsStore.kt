package me.rerere.common.platform.ios

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.COpaquePointerVar
import kotlinx.cinterop.CValuesRef
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.plus
import kotlinx.cinterop.pointed
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import me.rerere.common.platform.SecureSettingsStore
import platform.CoreFoundation.CFDataGetBytePtr
import platform.CoreFoundation.CFDataGetLength
import platform.CoreFoundation.CFDictionaryCreate
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringCreateWithCString
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFStringEncodingUTF8
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecItemNotFound
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData
import platform.posix.memcpy

/** Keychain-backed storage for provider keys and other LastChat secrets. */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class IosSecureSettingsStore(
    private val service: String = "lastchat.rikkafork.cocolal",
) : SecureSettingsStore {
    override suspend fun readString(key: String): String? = memScoped {
        val query = keychainDictionary(
            account = key,
            extra = listOf(
                kSecReturnData to kCFBooleanTrue,
                kSecMatchLimit to kSecMatchLimitOne,
            ),
        ) ?: return@memScoped null
        try {
            val result = alloc<CFTypeRefVar>()
            val status = SecItemCopyMatching(query = query, result = result.ptr)
            when (status) {
                errSecItemNotFound -> null
                errSecSuccess -> result.value?.readKeychainString()
                // Unsigned simulator builds have no keychain entitlement and return
                // errSecMissingEntitlement (-34018). A thrown status used to abort
                // the process. A Kotlin Map cast to CFDictionaryRef does too.
                else -> {
                    iosNsLog("LASTCHAT_KEYCHAIN read status=$status key=$key")
                    null
                }
            }
        } finally {
            CFRelease(query)
        }
    }

    override suspend fun writeString(key: String, value: String) {
        deleteItem(key)
        val secret = value.encodeToByteArray().toCFData() ?: return
        val query = keychainDictionary(
            account = key,
            extra = listOf(
                kSecAttrAccessible to kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly,
                kSecValueData to secret,
            ),
        )
        CFRelease(secret)
        if (query == null) return
        try {
            val status = SecItemAdd(attributes = query, result = null)
            if (status != errSecSuccess) {
                iosNsLog("LASTCHAT_KEYCHAIN write status=$status key=$key")
            }
        } finally {
            CFRelease(query)
        }
    }

    override suspend fun remove(key: String) {
        deleteItem(key)
    }

    private fun deleteItem(key: String) {
        val query = keychainDictionary(account = key, extra = emptyList()) ?: return
        try {
            val status = SecItemDelete(query)
            if (status != errSecSuccess && status != errSecItemNotFound) {
                iosNsLog("LASTCHAT_KEYCHAIN delete status=$status key=$key")
            }
        } finally {
            CFRelease(query)
        }
    }

    private fun keychainDictionary(
        account: String,
        extra: List<Pair<CFStringRef?, CValuesRef<*>?>>,
    ): CFDictionaryRef? = memScoped {
        val serviceString = CFStringCreateWithCString(null, service, kCFStringEncodingUTF8)
        val accountString = CFStringCreateWithCString(null, account, kCFStringEncodingUTF8)
        if (serviceString == null || accountString == null) {
            if (serviceString != null) CFRelease(serviceString)
            if (accountString != null) CFRelease(accountString)
            return@memScoped null
        }
        val entries = listOf(
            kSecClass to kSecClassGenericPassword,
            kSecAttrService to serviceString,
            kSecAttrAccount to accountString,
        ) + extra
        val keySlots = allocArray<COpaquePointerVar>(entries.size)
        val valueSlots = allocArray<COpaquePointerVar>(entries.size)
        entries.forEachIndexed { index, (entryKey, entryValue) ->
            keySlots.plus(index.toLong())!!.pointed.value = entryKey
            valueSlots.plus(index.toLong())!!.pointed.value = entryValue?.getPointer(this)
        }
        val dictionary = CFDictionaryCreate(
            allocator = null,
            keys = keySlots,
            values = valueSlots,
            numValues = entries.size.toLong(),
            keyCallBacks = kCFTypeDictionaryKeyCallBacks.ptr,
            valueCallBacks = kCFTypeDictionaryValueCallBacks.ptr,
        )
        CFRelease(serviceString)
        CFRelease(accountString)
        dictionary
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun ByteArray.toCFData(): platform.CoreFoundation.CFDataRef? {
    if (isEmpty()) {
        return platform.CoreFoundation.CFDataCreate(null, null, 0)
    }
    return usePinned { pinned ->
        platform.CoreFoundation.CFDataCreate(
            allocator = null,
            bytes = pinned.addressOf(0).reinterpret(),
            length = size.toLong(),
        )
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun kotlinx.cinterop.CPointer<*>.readKeychainString(): String? {
    val length = CFDataGetLength(reinterpret())
    if (length <= 0L) return null
    val bytes = CFDataGetBytePtr(reinterpret()) ?: return null
    return ByteArray(length.toInt()).also { out ->
        out.usePinned { pinned ->
            memcpy(pinned.addressOf(0), bytes, length.toULong())
        }
    }.decodeToString()
}
