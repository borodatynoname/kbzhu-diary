package dev.kbzhu

import dev.kbzhu.domain.model.DiarySnapshot
import dev.kbzhu.data.local.JsonDiaryCodec
import dev.kbzhu.domain.model.ActivityLevel
import dev.kbzhu.domain.model.Sex
import dev.kbzhu.domain.model.UserProfile
import dev.kbzhu.domain.model.WeightGoal
import dev.kbzhu.fixtures.Version1DiaryFixtures
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails

class DiaryCodecTest {
    @Test fun frozenCompleteDocumentRetainsEveryWireValue() {
        val original = Json.parseToJsonElement(Version1DiaryFixtures.CompleteDiary)
        val encoded = JsonDiaryCodec.encode(JsonDiaryCodec.decode(Version1DiaryFixtures.CompleteDiary))
        assertEquals(original, Json.parseToJsonElement(encoded))
    }

    @Test fun everyEnumUsesTheExistingWireSpelling() {
        val sexes = mapOf(Sex.Male to "Male", Sex.Female to "Female")
        val activities = mapOf(
            ActivityLevel.Sedentary to "Sedentary", ActivityLevel.Light to "Light",
            ActivityLevel.Moderate to "Moderate", ActivityLevel.High to "High",
            ActivityLevel.VeryHigh to "VeryHigh",
        )
        val goals = mapOf(WeightGoal.Lose to "Lose", WeightGoal.Maintain to "Maintain", WeightGoal.Gain to "Gain")
        for ((sex, sexWire) in sexes) for ((activity, activityWire) in activities) for ((goal, goalWire) in goals) {
            val snapshot = DiarySnapshot(profile = UserProfile(30, sex, 180.0, 80.0, activity, goal))
            val encoded = JsonDiaryCodec.encode(snapshot)
            val profile = Json.parseToJsonElement(encoded).jsonObject.getValue("profile").jsonObject
            assertEquals(sexWire, profile.getValue("sex").jsonPrimitive.content)
            assertEquals(activityWire, profile.getValue("activity").jsonPrimitive.content)
            assertEquals(goalWire, profile.getValue("goal").jsonPrimitive.content)
            assertEquals(snapshot, JsonDiaryCodec.decode(encoded))
        }
    }

    @Test fun unknownFieldsAreIgnoredButUnknownEnumValuesAreRejected() {
        assertEquals(DiarySnapshot(), JsonDiaryCodec.decode("""{"futureField": true}"""))
        assertFails { JsonDiaryCodec.decode(Version1DiaryFixtures.CalculatedProfile.replace("Male", "Unknown")) }
    }
}
