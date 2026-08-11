package de.wobilix.mytimetagging

import de.wobilix.ui.components.FeedbackCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FakeFeedbackRepository : FeedbackRepository {
    var lastCategory: FeedbackCategory? = null
    var lastDescription: String? = null
    var lastMetadata: String? = null
    var lastEmail: String? = null
    var shouldSucceed = true
    var closeCalled = false

    override suspend fun submitFeedback(
        category: FeedbackCategory,
        description: String,
        metadata: String,
        email: String
    ): Result<Unit> {
        lastCategory = category
        lastDescription = description
        lastMetadata = metadata
        lastEmail = email
        return if (shouldSucceed) Result.success(Unit) else Result.failure(Exception("Mock Error"))
    }

    override fun close() {
        closeCalled = true
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class FeedbackViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: FakeFeedbackRepository
    private lateinit var viewModel: FeedbackViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeFeedbackRepository()
        viewModel = FeedbackViewModel(repository)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState() {
        assertFalse(viewModel.showDialog)
        assertFalse(viewModel.isLoading)
        assertFalse(viewModel.isSuccess)
        assertNull(viewModel.error)
    }

    @Test
    fun openFlow() {
        viewModel.open()
        assertTrue(viewModel.showDialog)
        assertFalse(viewModel.isSuccess)
        assertNull(viewModel.error)
    }

    @Test
    fun dismissFlow() {
        viewModel.open()
        viewModel.dismiss()
        assertFalse(viewModel.showDialog)
    }

    @Test
    fun submitSuccess() = runTest {
        viewModel.submit(FeedbackCategory.Bug, "test@example.com", "App crashed", true)
        
        // With UnconfinedTestDispatcher, it runs immediately until suspension.
        // Fake repo doesn't suspend, so it completes immediately.
        assertFalse(viewModel.isLoading)
        assertTrue(viewModel.isSuccess)
        assertNull(viewModel.error)
        
        assertEquals(FeedbackCategory.Bug, repository.lastCategory)
        assertEquals("App crashed", repository.lastDescription)
        assertEquals("test@example.com", repository.lastEmail)
        assertTrue(repository.lastMetadata?.contains("App:") == true)
    }

    @Test
    fun submitFailure() = runTest {
        repository.shouldSucceed = false
        viewModel.submit(FeedbackCategory.Feature, "user@test.com", "Need dark mode", false)
        
        assertFalse(viewModel.isLoading)
        assertFalse(viewModel.isSuccess)
        assertEquals("Mock Error", viewModel.error)
        assertEquals("Not included", repository.lastMetadata)
    }
    
    @Test
    fun dismissDisabledDuringLoading() = runTest {
        val suspendingRepo = object : FeedbackRepository {
            override suspend fun submitFeedback(category: FeedbackCategory, description: String, metadata: String, email: String): Result<Unit> {
                kotlinx.coroutines.delay(1000)
                return Result.success(Unit)
            }
            override fun close() {}
        }
        val vm = FeedbackViewModel(suspendingRepo)
        
        vm.open()
        vm.submit(FeedbackCategory.Bug, "", "", false)
        
        // Should be suspended at delay(1000)
        assertTrue(vm.isLoading)
        
        vm.dismiss()
        assertTrue(vm.showDialog, "Dialog should not dismiss while loading")
    }
}
