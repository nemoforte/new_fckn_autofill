package com.example.autofill.new_fckn_autofill

import android.app.assist.AssistStructure
import android.os.CancellationSignal
import android.service.autofill.AutofillService
import android.service.autofill.FillCallback
import android.service.autofill.FillRequest
import android.service.autofill.FillResponse
import android.service.autofill.SaveCallback
import android.service.autofill.SaveRequest
import android.util.Log

class MyAutofillService : AutofillService() {

    companion object {
        private const val TAG = "MyAutofillService"
    }

    override fun onFillRequest(
        request: FillRequest,
        cancellationSignal: CancellationSignal,
        callback: FillCallback
    ) {
        Log.d(TAG, "onFillRequest called")

        val contexts = request.fillContexts
        if (contexts.isNotEmpty()) {
            val structure = contexts.last().structure
            logStructure(structure)
        }

        // Na razie nie zwracamy jeszcze datasetów do autofill.
        // Chcemy najpierw potwierdzić, że system wywołuje usługę.
        callback.onSuccess(null)
    }

    override fun onSaveRequest(
        request: SaveRequest,
        callback: SaveCallback
    ) {
        Log.d(TAG, "onSaveRequest called")

        val contexts = request.fillContexts
        if (contexts.isNotEmpty()) {
            val structure = contexts.last().structure
            logStructure(structure)
        }

        // Na razie tylko potwierdzamy odbiór save request.
        callback.onSuccess()
    }

    private fun logStructure(structure: AssistStructure) {
        val nodes = structure.windowNodeCount
        Log.d(TAG, "windowNodeCount = $nodes")

        for (i in 0 until nodes) {
            val windowNode = structure.getWindowNodeAt(i)
            val rootNode = windowNode.rootViewNode
            traverseNode(rootNode, 0)
        }
    }

    private fun traverseNode(node: AssistStructure.ViewNode, depth: Int) {
        val indent = " ".repeat(depth * 2)

        val autofillHints = node.autofillHints?.joinToString()
        val autofillId = node.autofillId
        val hint = node.hint
        val idEntry = node.idEntry
        val className = node.className
        val text = node.text?.toString()

        Log.d(
            TAG,
            "${indent}class=$className idEntry=$idEntry hint=$hint autofillHints=$autofillHints text=$text autofillId=$autofillId"
        )

        for (i in 0 until node.childCount) {
            traverseNode(node.getChildAt(i), depth + 1)
        }
    }
}