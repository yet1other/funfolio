package com.app.common.decompose

import com.arkivanov.decompose.router.stack.ChildStack

/**
 * The first child instance of type [T] anywhere in the stack, from the bottom.
 *
 * A game screen kept under its result panel is found this way whether or not
 * it is the active child.
 */
inline fun <reified T : Any> ChildStack<*, *>.firstInstanceOf(): T? =
    items.firstNotNullOfOrNull { it.instance as? T }
