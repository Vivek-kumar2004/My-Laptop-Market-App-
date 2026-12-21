package com.mylaptopmarket.repository

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull

object FlexibleIntSerializer : KSerializer<Int?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("FlexibleInt", PrimitiveKind.INT)

    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    override fun serialize(encoder: Encoder, value: Int?) {
        if (value == null) encoder.encodeNull() else encoder.encodeInt(value)
    }

    override fun deserialize(decoder: Decoder): Int? {
        val input = decoder as? JsonDecoder ?: return runCatching { decoder.decodeInt() }.getOrNull()
        return when (val element = input.decodeJsonElement()) {
            JsonNull -> null
            is JsonPrimitive -> when {
                element.booleanOrNull != null -> if (element.booleanOrNull == true) 1 else 0
                element.intOrNull != null -> element.intOrNull
                element.isString -> element.content.trim().toIntOrNull()
                    ?: if (element.content.equals("true", ignoreCase = true)) 1 else 0
                else -> null
            }
            else -> null
        }
    }
}
