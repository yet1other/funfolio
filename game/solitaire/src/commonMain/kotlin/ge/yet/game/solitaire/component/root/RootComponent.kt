package ge.yet.game.solitaire.component.root

import com.arkivanov.decompose.ComponentContext

/** The session-owned root. Its Game and Result children come with the store. */
interface RootComponent

internal class DefaultRootComponent(
    componentContext: ComponentContext,
) : RootComponent, ComponentContext by componentContext
