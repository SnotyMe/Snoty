package me.snoty.utils.template.liquid.tag

import liqp.tags.Tag
import org.koin.core.component.KoinComponent
import org.slf4j.Logger

interface TagFactory : KoinComponent {
	fun createTag(logger: Logger): Tag
}
