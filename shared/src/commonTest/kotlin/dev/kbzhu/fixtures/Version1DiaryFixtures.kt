package dev.kbzhu.fixtures

/** Frozen, fictional v1 documents; do not generate these with the current serializer. */
internal object Version1DiaryFixtures {
    const val OmittedDefaults = "{}"

    val ExplicitDefaults = """
        {
          "schemaVersion": 1,
          "profile": null,
          "manualTarget": null,
          "foods": [],
          "entries": []
        }
    """.trimIndent()

    val CalculatedProfile = """
        {
          "profile": {
            "age": 30,
            "sex": "Male",
            "heightCm": 180.0,
            "weightKg": 80.0,
            "activity": "Sedentary",
            "goal": "Maintain"
          }
        }
    """.trimIndent()

    val CompleteDiary = """
        {
          "schemaVersion": 1,
          "profile": {
            "age": 30,
            "sex": "Male",
            "heightCm": 180.25,
            "weightKg": 80.125,
            "activity": "Light",
            "goal": "Gain"
          },
          "manualTarget": {
            "calories": 2200.125,
            "protein": 120.123456789,
            "fat": 60.007,
            "carbs": 240.99999
          },
          "foods": [{
            "id": "fixture-food",
            "name": "Stored oats",
            "per100g": {"calories": 123.0, "protein": 7.3, "fat": 2.8, "carbs": 15.1}
          }],
          "entries": [{
            "id": "fixture-entry",
            "date": "2026-12-05",
            "foodName": "Original oats",
            "per100g": {"calories": 200.0, "protein": 10.0, "fat": 5.0, "carbs": 20.0},
            "grams": 37.54321
          }, {
            "id": "fixture-deleted-food-entry",
            "date": "2026-12-04",
            "foodName": "Deleted sample food",
            "per100g": {"calories": 80.0, "protein": 3.0, "fat": 2.0, "carbs": 12.0},
            "grams": 100.0
          }]
        }
    """.trimIndent()
}
