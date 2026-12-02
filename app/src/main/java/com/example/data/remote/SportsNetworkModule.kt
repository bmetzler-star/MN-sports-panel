package com.example.data.remote

import com.squareup.moshi.FromJson
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import com.squareup.moshi.Moshi
import com.squareup.moshi.ToJson
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

/**
 * Handles ESPN's polymorphic `score` JSON field, which is a String ("112") in scoreboard
 * responses and an Object ({"value": 112.0, "displayValue": "112"}) in team schedule responses.
 */
class EspnScoreAdapter {
  @FromJson
  fun fromJson(reader: JsonReader): EspnScoreValue? {
    return when (reader.peek()) {
      JsonReader.Token.NULL -> {
        reader.nextNull<Unit>()
        null
      }
      JsonReader.Token.STRING -> {
        val raw = reader.nextString().trim()
        EspnScoreValue(raw.toDoubleOrNull()?.toInt())
      }
      JsonReader.Token.NUMBER -> {
        EspnScoreValue(reader.nextDouble().toInt())
      }
      JsonReader.Token.BEGIN_OBJECT -> {
        var parsed: Int? = null
        reader.beginObject()
        while (reader.hasNext()) {
          when (reader.nextName()) {
            "displayValue" -> {
              if (reader.peek() == JsonReader.Token.STRING) {
                parsed = reader.nextString().trim().toDoubleOrNull()?.toInt() ?: parsed
              } else {
                reader.skipValue()
              }
            }
            "value" -> {
              if (reader.peek() == JsonReader.Token.NUMBER) {
                parsed = reader.nextDouble().toInt()
              } else {
                reader.skipValue()
              }
            }
            else -> reader.skipValue()
          }
        }
        reader.endObject()
        EspnScoreValue(parsed)
      }
      else -> {
        reader.skipValue()
        null
      }
    }
  }

  @ToJson
  fun toJson(writer: JsonWriter, value: EspnScoreValue?) {
    if (value?.points == null) {
      writer.nullValue()
    } else {
      writer.value(value.points)
    }
  }
}

object SportsNetworkModule {
  private val okHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(15, TimeUnit.SECONDS)
      .addInterceptor { chain ->
        val request =
          chain
            .request()
            .newBuilder()
            .header("Accept", "application/json")
            .header("User-Agent", "TwinCitiesLive-Android/1.0")
            .build()
        chain.proceed(request)
      }
      .build()
  }

  val moshi: Moshi by lazy {
    Moshi.Builder()
      .add(EspnScoreAdapter())
      .addLast(KotlinJsonAdapterFactory())
      .build()
  }

  val mlbApi: MlbApiService by lazy {
    Retrofit.Builder()
      .baseUrl("https://statsapi.mlb.com/api/v1/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(MlbApiService::class.java)
  }

  val nhlApi: NhlApiService by lazy {
    Retrofit.Builder()
      .baseUrl("https://api-web.nhle.com/v1/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(NhlApiService::class.java)
  }

  val espnNbaApi: EspnNbaApiService by lazy {
    Retrofit.Builder()
      .baseUrl("https://site.api.espn.com/apis/site/v2/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(EspnNbaApiService::class.java)
  }
}
