package io.github.dovahkiinyuzuko.wbms.client

import io.github.dovahkiinyuzuko.wbms.client.command.WbmsCommands
import io.github.dovahkiinyuzuko.wbms.client.hud.DistanceHudRenderer
import io.github.dovahkiinyuzuko.wbms.client.render.GuideRenderer
import net.fabricmc.api.ClientModInitializer

object WindmillBranchMiningSupportClient : ClientModInitializer {
    override fun onInitializeClient() {
        WbmsClientState.register()
        WbmsCommands.register()
        DistanceHudRenderer.register()
        GuideRenderer.register()
    }
}
