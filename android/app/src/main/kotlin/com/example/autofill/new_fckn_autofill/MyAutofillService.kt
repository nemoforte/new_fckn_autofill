package com.example.autofill.new_fckn_autofill

import android.app.assist.AssistStructure
import android.os.CancellationSignal
import android.service.autofill.AutofillService
import android.service.autofill.Dataset
import android.service.autofill.FillCallback
import android.service.autofill.FillRequest
import android.service.autofill.FillResponse
import android.service.autofill.SaveCallback
import android.service.autofill.SaveInfo
import android.service.autofill.SaveRequest
import android.util.Log
import android.view.autofill.AutofillId
import android.view.autofill.AutofillValue
import android.widget.RemoteViews

class MyAutofillService : AutofillService() {

    companion object {
        private const val TAG = "MyAutofillService"

        // Testowe dane
        private const val TEST_USERNAME = "test@example.com"
        private const val TEST_PASSWORD = "SuperSecret123!"
    }

    override fun onFillRequest(
        request: FillRequest,
        cancellationSignal: CancellationSignal,
        callback: FillCallback
    ) {
        Log.d(TAG, "onFillRequest called")

        val contexts = request.fillContexts
        if (contexts.isEmpty()) {
            Log.d(TAG, "No fill contexts, returning null response")
            callback.onSuccess(null)
            return
        }

        val structure = contexts.last().structure
        val parsed = parseStructure(structure)

        Log.d(
            TAG,
            "parsed usernameId=${parsed.usernameId}, passwordId=${parsed.passwordId}"
        )

        val usernameId = parsed.usernameId
        val passwordId = parsed.passwordId

        if (usernameId == null && passwordId == null) {
            Log.d(TAG, "No autofillable fields found, returning null response")
            callback.onSuccess(null)
            return
        }

        val usernamePresentation =
            RemoteViews(packageName, R.layout.autofill_dataset_item).apply {
                setTextViewText(android.R.id.text1, "Uzupełnij login test@example.com")
            }

        val passwordPresentation =
            RemoteViews(packageName, R.layout.autofill_dataset_item).apply {
                setTextViewText(android.R.id.text1, "Uzupełnij zapisane dane")
            }

        val datasetBuilder = Dataset.Builder()

        if (usernameId != null) {
            datasetBuilder.setValue(
                usernameId,
                AutofillValue.forText(TEST_USERNAME),
                usernamePresentation
            )
        }

        if (passwordId != null) {
            datasetBuilder.setValue(
                passwordId,
                AutofillValue.forText(TEST_PASSWORD),
                passwordPresentation
            )
        }

        val dataset = datasetBuilder.build()

        val requiredIds = mutableListOf<AutofillId>()
        if (usernameId != null) requiredIds.add(usernameId)
        if (passwordId != null) requiredIds.add(passwordId)

        val responseBuilder = FillResponse.Builder()
            .addDataset(dataset)

        if (requiredIds.isNotEmpty()) {
            val saveInfo = SaveInfo.Builder(
                SaveInfo.SAVE_DATA_TYPE_USERNAME or SaveInfo.SAVE_DATA_TYPE_PASSWORD,
                requiredIds.toTypedArray()
            ).build()
            responseBuilder.setSaveInfo(saveInfo)
        }

        val response = responseBuilder.build()

        Log.d(
            TAG,
            "Returning FillResponse. usernameId=$usernameId passwordId=$passwordId requiredIds=${requiredIds.size}"
        )

        callback.onSuccess(response)
    }

    override fun onSaveRequest(
        request: SaveRequest,
        callback: SaveCallback
    ) {
        Log.d(TAG, "onSaveRequest called")

        val contexts = request.fillContexts
        if (contexts.isNotEmpty()) {
            val structure = contexts.last().structure
            val parsed = parseStructure(structure)

            Log.d(TAG, "SAVE username=${parsed.usernameValue}")
            Log.d(TAG, "SAVE password=${parsed.passwordValue}")
        }

        callback.onSuccess()
    }

    private fun parseStructure(structure: AssistStructure): ParsedStructure {
        val parsed = ParsedStructure()

        for (i in 0 until structure.windowNodeCount) {
            val windowNode = structure.getWindowNodeAt(i)
            val rootNode = windowNode.rootViewNode
            traverseNode(rootNode, parsed)
        }

        return parsed
    }

    private fun traverseNode(
        node: AssistStructure.ViewNode,
        parsed: ParsedStructure
    ) {
        val hints = node.autofillHints?.map { it.lowercase() } ?: emptyList()
        val hintText = node.hint?.lowercase() ?: ""
        val idEntry = node.idEntry?.lowercase() ?: ""
        val text = node.text?.toString() ?: ""

        logNode(node)

        val isPasswordField =
            hints.any { it.contains("password") } ||
                    hintText.contains("password") ||
                    hintText.contains("hasło") ||
                    idEntry.contains("password") ||
                    idEntry.contains("pass")

        val isUsernameField =
            hints.any { it.contains("username") || it.contains("email") || it.contains("login") } ||
                    hintText.contains("email") ||
                    hintText.contains("e-mail") ||
                    hintText.contains("login") ||
                    hintText.contains("username") ||
                    hintText.contains("user") ||
                    idEntry.contains("email") ||
                    idEntry.contains("login") ||
                    idEntry.contains("user") ||
                    idEntry.contains("username")

        val autofillId = node.autofillId

        if (autofillId != null) {
            if (parsed.passwordId == null && isPasswordField) {
                parsed.passwordId = autofillId
                parsed.passwordValue = text
            } else if (parsed.usernameId == null && isUsernameField) {
                parsed.usernameId = autofillId
                parsed.usernameValue = text
            }
        }

        for (i in 0 until node.childCount) {
            traverseNode(node.getChildAt(i), parsed)
        }
    }

    private fun logNode(node: AssistStructure.ViewNode) {
        val autofillHints = node.autofillHints?.joinToString()
        val autofillId = node.autofillId
        val hint = node.hint
        val idEntry = node.idEntry
        val className = node.className
        val text = node.text?.toString()
        val focused = node.isFocused

        Log.d(
            TAG,
            "class=$className idEntry=$idEntry hint=$hint autofillHints=$autofillHints text=$text autofillId=$autofillId focused=$focused"
        )
    }

    private data class ParsedStructure(
        var usernameId: AutofillId? = null,
        var passwordId: AutofillId? = null,
        var usernameValue: String? = null,
        var passwordValue: String? = null
    )
}