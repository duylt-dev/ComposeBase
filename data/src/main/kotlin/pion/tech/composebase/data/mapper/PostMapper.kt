package pion.tech.composebase.data.mapper

import pion.tech.composebase.data.local.entity.PostEntity
import pion.tech.composebase.data.remote.dto.PostDto
import pion.tech.composebase.domain.model.Post

internal fun PostDto.toEntity() = PostEntity(id = id, title = title, body = body)

internal fun PostEntity.toDomain() = Post(id = id, title = title, body = body)
