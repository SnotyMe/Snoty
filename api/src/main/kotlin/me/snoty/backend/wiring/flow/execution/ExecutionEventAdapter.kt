package me.snoty.backend.wiring.flow.execution

import me.snoty.extension.adapter.Adapter

interface ExecutionEventAdapter : Adapter {
    companion object {
        const val CONFIG_GROUP = "executionevent"
    }
}
