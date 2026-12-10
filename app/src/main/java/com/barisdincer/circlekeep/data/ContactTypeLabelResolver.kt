package com.barisdincer.circlekeep.data

/**
 * Single portable source of truth for resolving contact type labels and models
 * without silently mutating unknown or unloaded keys into CALL.
 */
object ContactTypeLabelResolver {
    fun labelFor(key: String, contactTypes: List<ContactType>): String {
        val found = contactTypes.firstOrNull { it.key == key }
        if (found != null) return found.label
        return defaultLabelFor(key)
    }

    fun resolve(key: String, contactTypes: List<ContactType>): ContactType {
        contactTypes.firstOrNull { it.key == key }?.let { return it }
        DefaultContactTypes.all.firstOrNull { it.key == key }?.let { return it }
        return ContactType(
            key = key,
            label = defaultLabelFor(key),
            isDefault = false,
            isActive = true,
            sortOrder = Int.MAX_VALUE,
        )
    }

    private fun defaultLabelFor(key: String): String = when (key) {
        DefaultContactTypes.CALL -> "Arama"
        DefaultContactTypes.MESSAGE -> "Mesaj"
        DefaultContactTypes.MEETING -> "Buluşma"
        else -> if (key.startsWith("CUSTOM_")) "Özel temas" else key
    }
}
