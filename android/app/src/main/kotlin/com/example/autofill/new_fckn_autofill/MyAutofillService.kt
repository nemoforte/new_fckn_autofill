package com.example.autofill.new_fckn_autofill

import android.app.assist.AssistStructure
import android.os.Build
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
            callback.onSuccess(null)
            return
        }

        val structure = contexts.last().structure
        val parsed = parseStructure(structure)

        Log.d(
            TAG,
            "parsed usernameId=${parsed.usernameId}, passwordId=${parsed.passwordId}"
        )

        // Na początek obsługujemy tylko formularze, gdzie znaleźliśmy oba pola.
        if (parsed.usernameId == null || parsed.passwordId == null) {
            callback.onSuccess(null)
            return
        }

        val usernameId = parsed.usernameId!!
        val passwordId = parsed.passwordId!!

        val presentation = RemoteViews(packageName, R.layout.autofill_dataset_item).apply {
            setTextViewText(android.R.id.text1, "Wypełnij test@example.com")
        }

        val dataset = Dataset.Builder(presentation)
            .setValue(
                usernameId,
                AutofillValue.forText(TEST_USERNAME)
            )
            .setValue(
                passwordId,
                AutofillValue.forText(TEST_PASSWORD)
            )
            .build()

        val saveInfo = SaveInfo.Builder(
            SaveInfo.SAVE_DATA_TYPE_USERNAME or SaveInfo.SAVE_DATA_TYPE_PASSWORD,
            arrayOf(usernameId, passwordId)
        ).build()

        val response = FillResponse.Builder()
            .addDataset(dataset)
            .setSaveInfo(saveInfo)
            .build()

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

        Log.d(
            TAG,
            "class=$className idEntry=$idEntry hint=$hint autofillHints=$autofillHints text=$text autofillId=$autofillId"
        )
    }

    private data class ParsedStructure(
        var usernameId: AutofillId? = null,
        var passwordId: AutofillId? = null,
        var usernameValue: String? = null,
        var passwordValue: String? = null
    )
}