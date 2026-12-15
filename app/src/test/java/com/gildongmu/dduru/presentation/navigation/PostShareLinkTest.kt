package com.gildongmu.dduru.presentation.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PostShareLinkTest {
    @Test
    fun `게시글 링크에서 양수 ID를 읽는다`() {
        assertEquals(123L, sharedPostIdFromUrl(postShareUrl(123L)))
        assertEquals(123L, sharedPostIdFromUrl("https://api.dduru.app/share/posts/123?source=chat"))
    }

    @Test
    fun `다른 주소와 잘못된 게시글 ID는 무시한다`() {
        listOf(
            null,
            "http://api.dduru.app/share/posts/123",
            "https://example.com/share/posts/123",
            "https://api.dduru.app/share/posts/0",
            "https://api.dduru.app/share/posts/-1",
            "https://api.dduru.app/share/posts/abc",
            "https://api.dduru.app/share/posts/123/extra",
            "https://api.dduru.app/share/posts/123/",
            "https://api.dduru.app:443/share/posts/123"
        ).forEach { assertNull(sharedPostIdFromUrl(it)) }
    }
}
