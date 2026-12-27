package com.spiderbiggen.tazza.presentation

import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.minus
import kotlinx.collections.immutable.plus
import kotlinx.collections.immutable.toPersistentSet
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.SetSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/** Adds [item], or removes it when it is there. */
internal fun <T> PersistentSet<T>.toggle(item: T): PersistentSet<T> =
    if (item in this) this - item else this + item

/** Stores a [PersistentSet] like any other set, which the library has no serializer for. */
internal class PersistentSetSerializer<T>(element: KSerializer<T>) : KSerializer<PersistentSet<T>> {
    private val set = SetSerializer(element)

    override val descriptor =
        SerialDescriptor("com.spiderbiggen.tazza.PersistentSet", set.descriptor)

    override fun serialize(encoder: Encoder, value: PersistentSet<T>) =
        set.serialize(encoder, value)

    override fun deserialize(decoder: Decoder): PersistentSet<T> =
        set.deserialize(decoder).toPersistentSet()
}
