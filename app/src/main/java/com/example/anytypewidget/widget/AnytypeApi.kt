package com.example.anytypewidget.widget

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

data class CollectionObject(
    val id: String,
    val name: String,
    val space_id: String? = null,
    val type: String? = null,
    val properties: Map<String, Any?>? = null
)

data class CollectionObjectsResponse(
    val data: List<CollectionObject> = emptyList(),
    val total: Int = 0,
    val has_more: Boolean = false
)

interface AnytypeApi {

    @GET("v2/spaces/{spaceId}/collections/{collectionId}/objects")
    suspend fun listCollectionObjects(
        @Header("Authorization") authorization: String,
        @Path("spaceId") spaceId: String,
        @Path("collectionId") collectionId: String,
        @Query("limit") limit: Int = 20
    ): CollectionObjectsResponse

    companion object {
        fun create(baseUrl: String): AnytypeApi {
            val normalized = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
            val retrofit = Retrofit.Builder()
                .baseUrl(normalized)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
            return retrofit.create(AnytypeApi::class.java)
        }
    }
}
