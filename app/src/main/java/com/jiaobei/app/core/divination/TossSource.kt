package com.jiaobei.app.core.divination

/** How a toss was triggered. Persisted in history for transparency. */
enum class TossSource(val storageKey: String, val label: String) {
    SHAKE("shake", "摇动"),
    MANUAL("manual", "手动"),
    ;

    companion object {
        fun fromStorageKey(value: String?): TossSource =
            entries.firstOrNull { it.storageKey == value } ?: MANUAL
    }
}