package pion.tech.composebase.data.remote.api

import pion.tech.composebase.data.remote.dto.PostDto
import retrofit2.http.GET

internal interface PostApiService {
    @GET("posts")
    suspend fun getPosts(): List<PostDto>
}
