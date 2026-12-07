package com.manikandan.data.service

import java.util.Collections

internal actual fun <K, V> createSynchronizedMap(): MutableMap<K, V> = Collections.synchronizedMap(HashMap())
