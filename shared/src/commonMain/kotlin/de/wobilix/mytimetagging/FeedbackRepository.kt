package de.wobilix.mytimetagging

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.wobilix.ui.components.FeedbackCategory
import io.ktor.client.HttpClient
import io.ktor.client.request.headers
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class GitHubIssue(
    val title: String,
    val body: String,
    val labels: List<String>
)

interface FeedbackRepository {
    suspend fun submitFeedback(
        category: FeedbackCategory,
        description: String,
        metadata: String,
        email: String = ""
    ): Result<Unit>
    fun close()
}

class GitHubFeedbackRepository(private val client: HttpClient) : FeedbackRepository {

    override suspend fun submitFeedback(
        category: FeedbackCategory,
        description: String,
        metadata: String,
        email: String
    ): Result<Unit> {
        val repo = BuildKonfig.GITHUB_REPO
        val token = BuildKonfig.GITHUB_TOKEN

        if (repo.isBlank() || token.isBlank()) {
            return Result.failure(Exception("GitHub configuration missing"))
        }

        val url = "https://api.github.com/repos/$repo/issues"

        val title = "[Feedback] ${category.name}: ${description.take(60)}"
        val body = buildString {
            appendLine("## ${category.name}")
            appendLine()
            appendLine("**Description:**")
            appendLine(description)
            appendLine()
            if (email.isNotBlank()) {
                appendLine("**Contact:** $email")
                appendLine()
            }
            appendLine("**Device Info:**")
            appendLine("```")
            appendLine(metadata)
            appendLine("```")
        }

        val labels = when (category) {
            FeedbackCategory.Bug -> listOf("bug", "feedback")
            FeedbackCategory.Feature -> listOf("enhancement", "feedback")
            FeedbackCategory.Other -> listOf("feedback")
        }

        return try {
            val requestBody = GitHubIssue(
                title = title,
                body = body,
                labels = labels
            )
            val response = client.post(url) {
                contentType(ContentType.Application.Json)
                headers {
                    append(HttpHeaders.Authorization, "Bearer $token")
                    append(HttpHeaders.Accept, "application/vnd.github+json")
                    append("X-GitHub-Api-Version", "2022-11-28")
                }
                setBody(Json.encodeToString(requestBody))
            }
            if (response.status.isSuccess()) Result.success(Unit)
            else Result.failure(Exception("GitHub API error (${response.status})"))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Result.failure(e)
        }
    }

    override fun close() {
        client.close()
    }
}

class FeedbackViewModel(private val repository: FeedbackRepository) : ViewModel() {

    var showDialog by mutableStateOf(false)
    var isLoading by mutableStateOf(false)
        private set
    var isSuccess by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun open() {
        showDialog = true
        isSuccess = false
        error = null
    }

    fun dismiss() {
        if (!isLoading) {
            showDialog = false
            isSuccess = false
            error = null
        }
    }

    fun submit(category: FeedbackCategory, email: String, description: String, includeDeviceInfo: Boolean) {
        viewModelScope.launch {
            isLoading = true
            error = null
            val metadata = if (includeDeviceInfo) buildDeviceMetadata() else "Not included"
            val result = repository.submitFeedback(category, description, metadata, email)
            isLoading = false
            if (result.isSuccess) {
                isSuccess = true
            } else {
                error = result.exceptionOrNull()?.message ?: "Unknown error"
            }
        }
    }

    private fun buildDeviceMetadata(): String = buildString {
        appendLine("App: ${BuildKonfig.APP_NAME} ${BuildKonfig.VERSION_NAME} (${BuildKonfig.VERSION_CODE})")
    }

    override fun onCleared() {
        super.onCleared()
        repository.close()
    }

    companion object {
        fun createHttpClient(): HttpClient = createPlatformHttpClient()
    }
}
