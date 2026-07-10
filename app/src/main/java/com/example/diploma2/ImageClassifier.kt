package com.example.diploma2

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.annotation.RequiresApi
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.support.common.ops.NormalizeOp
import org.tensorflow.lite.support.image.ImageProcessor
import org.tensorflow.lite.support.image.TensorImage
import org.tensorflow.lite.support.image.ops.ResizeOp
import org.tensorflow.lite.support.tensorbuffer.TensorBuffer
import java.io.FileInputStream
import java.io.IOException
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
@RequiresApi(Build.VERSION_CODES.CUPCAKE)
class ImageClassifier(context: Context) {

    companion object {
        private const val MODEL_FILE = "model.tflite"
        private const val IMAGE_SIZE = 300
    }

    private val interpreter: Interpreter = Interpreter(loadModelFile(context), Interpreter.Options())

    private val imageProcessor = ImageProcessor.Builder()
        .add(ResizeOp(IMAGE_SIZE, IMAGE_SIZE, ResizeOp.ResizeMethod.BILINEAR))
        .add(NormalizeOp(0f, 255f))
        .build()

    @Throws(IOException::class)

    private fun loadModelFile(context: Context): MappedByteBuffer {
        val fileDescriptor = context.assets.openFd(MODEL_FILE)
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel
        return fileChannel.map(FileChannel.MapMode.READ_ONLY,
            fileDescriptor.startOffset,
            fileDescriptor.declaredLength)
    }

    fun classify(bitmap: Bitmap): String {
        var tensorImage = TensorImage(DataType.FLOAT32)
        tensorImage.load(bitmap)
        tensorImage = imageProcessor.process(tensorImage)
        val outputBuffer = TensorBuffer.createFixedSize(intArrayOf(1, 1), DataType.FLOAT32)
        interpreter.run(tensorImage.buffer, outputBuffer.buffer.rewind())

        val confidence = 1.0f - outputBuffer.floatArray[0]
        val predictedClass = if (confidence >= 0.5f) 1 else 0
        if(predictedClass == 1){
            return "Potential signs of jaundice detected.\n" +
                    "Please make an appointment with a doctor.\n" +
                    "Confidence: %.2f%%".format(confidence * 100)
        }

        return ("No clear signs of jaundice detected.\n" +
                "If you have any doubts about your condition, please consult a doctor.\n" +
                "Confidence: %.2f%%").format(confidence * 100)
    }
}