package com.herberthorst.bibelquiz.stories

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.nio.LongBuffer

/** Führt das e5-Modell mit ONNX Runtime aus (CPU, 2 Threads) und mittelt über alle Wörter. */
class OnnxEmbedder(model: ByteArray, private val tokenizer: UnigramTokenizer) : TextEmbedder {
    private val env = OrtEnvironment.getEnvironment()
    private val session: OrtSession = env.createSession(
        model,
        OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(2)
            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
        },
    )
    private val inputs = session.inputNames

    override fun embed(text: String): FloatArray {
        val ids = tokenizer.encode(text)
        val shape = longArrayOf(1, ids.size.toLong())
        val tensors = buildMap {
            put("input_ids", OnnxTensor.createTensor(env, LongBuffer.wrap(LongArray(ids.size) { ids[it].toLong() }), shape))
            put("attention_mask", OnnxTensor.createTensor(env, LongBuffer.wrap(LongArray(ids.size) { 1L }), shape))
            if ("token_type_ids" in inputs) put("token_type_ids", OnnxTensor.createTensor(env, LongBuffer.wrap(LongArray(ids.size)), shape))
        }
        try {
            session.run(tensors).use { result ->
                @Suppress("UNCHECKED_CAST")
                val hidden = (result[0].value as Array<Array<FloatArray>>)[0]
                val mean = FloatArray(hidden[0].size)
                for (row in hidden) for (j in mean.indices) mean[j] += row[j]
                return mean.normalized()
            }
        } finally {
            tensors.values.forEach { it.close() }
        }
    }
}
