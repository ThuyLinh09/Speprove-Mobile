package com.example.speprove.cases

import android.app.Application
import com.example.speprove.data.local.LearningPathStore
import com.example.speprove.data.local.TokenStorage
import com.example.speprove.data.remote.ApiInterface
import com.example.speprove.data.remote.createApiGson
import com.example.speprove.data.repositoryImpl.LearningPathRepositoryImpl
import com.example.speprove.domain.exception.AppException
import com.example.speprove.domain.models.learningPath.*
import com.example.speprove.domain.models.speakingSession.SpeakingSessionType
import com.example.speprove.domain.params.learningPath.SaveGoalParams
import com.example.speprove.testing.QuietContext
import com.google.gson.JsonParser
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.*
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class LearningPathApiTest {
    private val server = MockWebServer().apply { start() }
    private val api = Retrofit.Builder()
        .baseUrl(server.url("/api/v1/"))
        .addConverterFactory(GsonConverterFactory.create(createApiGson()))
        .build().create(ApiInterface::class.java)
    private val tokens = mock<TokenStorage>()
    private val store by lazy { LearningPathStore(QuietContext(RuntimeEnvironment.getApplication()), tokens) }
    private val repository by lazy { LearningPathRepositoryImpl(api, store, tokens) }

    @Before
    fun signIn() {
        whenever(tokens.getAccountId()).thenReturn("an")
        whenever(tokens.accountSessionGeneration()).thenReturn(1L)
        whenever(tokens.getAccountIdForSession(1L)).thenReturn("an")
    }

    @After
    fun closeServer() = server.close()

    private fun respond(data: String, extra: String = "") {
        server.enqueue(MockResponse.Builder().body("""{"success":true,"data":$data$extra}""").build())
    }

    private fun request(method: String, path: String) =
        requireNotNull(server.takeRequest(2, TimeUnit.SECONDS)).also {
            assertEquals(method, it.method)
            assertEquals("/api/v1/$path", it.url.encodedPath)
        }

    private val session = """{"order":2,"date":"2026-01-07","minutes":30,"points":20,"tasks":[
        {"id":"a","type":"ANSWER","part":1,"points":10,"done":true,"scoring":false,"wordCount":0,
         "question":{"id":"q1","forecastQuestionId":"f1","content":"Where do you live?"},
         "result":{"fluency":5.5,"lexical":5.0,"grammar":5.0,"pronunciation":6.0,"overall":5.5}},
        {"id":"r","type":"REDO","part":1,"points":10,"done":false,"scoring":false,"wordCount":0,
         "question":{"id":"q1","forecastQuestionId":"f1","content":"Where do you live?"}},
        {"id":"x","part":1,"points":0,"done":false,"scoring":false,"wordCount":0}]}"""

    private val path = """{"stage":"ACTIVE","balance":40,
        "goal":{"targetBand":6.5,"examDate":null,"studyDays":[1,3,5],"pace":"NORMAL"},
        "level":{"overall":5.0,"source":"PLACEMENT"},"levelHint":{"suggested":5.5},
        "test":{"kind":"MILESTONE","state":"AVAILABLE","mockTestId":null},
        "session":$session,
        "week":{"sessionsDone":1,"sessionsPlanned":3,"focus":{"criterion":"fluency"},
          "days":[{"date":"2026-01-05","state":"DONE"},{"date":"2026-01-07"}]},
        "step":{"number":1,"sessionsDone":1,"sessionsPlanned":6,"reward":20,
          "stops":[{"number":1,"state":"DONE","date":"2026-01-05"},{"number":2,"session":$session}]},
        "journey":{"milestones":[{"band":5.5,"weeks":6,"state":"CURRENT","reward":50},{"band":6.0,"weeks":7,"reward":50}]},
        "tight":{"reachableBand":5.5},
        "news":[{"key":"n","type":"MILESTONE_PASSED","points":50,"passed":{"from":4.5,"to":5.0,"weeks":4,"sessions":12}},
          {"key":"unknown","points":0}]}"""

    @Test
    fun `TC-AND-104 the path response is read and kept for the widget`() = runBlocking {
        respond(path)
        val result = repository.getLearningPath()
        request("GET", "learning-path/me")
        assertEquals(6.5, result.goal?.targetBand)
        assertEquals(SpeakingSessionType.MILESTONE, result.test?.kind)
        assertEquals(5.5, result.currentMilestone?.band)
        assertEquals(listOf("a", "r"), result.session?.tasks?.map { it.id })
        assertEquals("r", result.session?.nextTask?.id)
        assertEquals(StudyDayState.WAITING, result.week?.days?.last()?.state)
        assertEquals(StopState.LATER, result.step?.stops?.last()?.state)
        assertEquals(listOf("n"), result.news.map { it.key })
        val saved = requireNotNull(store.read())
        assertEquals(1, saved.tasksDone)
        assertEquals(PathTaskType.REDO, saved.nextTaskType)
        assertEquals("2026-01-05", saved.lastDoneDate)
    }

    @Test
    fun `TC-AND-105 saving a goal sends an explicit empty exam date`() = runBlocking {
        respond(path)
        repository.saveGoal(SaveGoalParams(6.5, null, listOf(1, 3, 5), Pace.NORMAL, null))
        val body = JsonParser.parseString(requireNotNull(request("PUT", "learning-path/goal").body).utf8()).asJsonObject
        assertTrue(body["examDate"].isJsonNull)
        assertEquals(6.5, body["targetBand"].asDouble, 0.0)
        assertEquals(3, body["studyDays"].asJsonArray.size())
        assertFalse(body.has("speakingBand"))
    }

    @Test
    fun `TC-AND-106 pace options and progress are read from the server`() = runBlocking {
        respond("""[{"pace":"FAST","minutes":45,"byDays":{"3":{"credits":90,"weeks":8,"totalWeeks":16},"x":{"credits":1,"weeks":1}}}]""")
        val option = repository.getPaceOptions(5.0, 6.0).single()
        assertEquals("5.0", request("GET", "learning-path/pace-options").url.queryParameter("from"))
        assertEquals(mapOf(3 to PaceEstimate(90, 8, 16)), option.byDays)
        respond("""{"tests":[{"id":"t","kind":"PLACEMENT","overall":5.0,"at":"2026-01-01"},{"id":"u","overall":5.0}],
            "weeks":[{"number":1,"criteria":{"fluency":5.0},"speechRateWpm":110.5}]}""")
        val progress = repository.getProgress()
        assertEquals(listOf("t"), progress.tests.map { it.id })
        assertEquals(5.0, progress.weeks.single().criteria?.get(Criterion.FLUENCY))
    }

    @Test
    fun `TC-AND-107 a level test without an id is rejected`() = runBlocking {
        respond("""{"mockTestId":""}""")
        assertSame(AppException.InvalidServerResponse, runCatching { repository.startLevelTest() }.exceptionOrNull())
        respond("""{"mockTestId":"m1"}""")
        assertEquals("m1", repository.startLevelTest())
        respond(path)
        repository.completeTask("words")
        request("POST", "learning-path/test")
        request("POST", "learning-path/test")
        request("PUT", "learning-path/task/words/complete")
        Unit
    }
}
