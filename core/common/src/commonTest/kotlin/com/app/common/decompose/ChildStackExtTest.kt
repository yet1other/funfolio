package com.app.common.decompose

import com.arkivanov.decompose.Child
import com.arkivanov.decompose.router.stack.ChildStack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ChildStackExtTest {
    private sealed interface Screen {
        data class Playing(val id: Int) : Screen
        data object Result : Screen
    }

    @Test
    fun finds_the_bottom_child_under_the_active_one() {
        val stack = ChildStack(
            backStack = listOf(Child.Created(configuration = "playing", instance = Screen.Playing(1))),
            active = Child.Created(configuration = "result", instance = Screen.Result),
        )

        assertEquals(Screen.Playing(1), stack.firstInstanceOf<Screen.Playing>())
        assertEquals(Screen.Result, stack.firstInstanceOf<Screen.Result>())
    }

    @Test
    fun returns_null_when_no_child_matches() {
        val stack = ChildStack(configuration = "result", instance = Screen.Result)

        assertNull(stack.firstInstanceOf<Screen.Playing>())
    }
}
