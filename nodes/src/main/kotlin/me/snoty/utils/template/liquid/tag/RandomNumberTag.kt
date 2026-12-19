package me.snoty.utils.template.liquid.tag

import liqp.TemplateContext
import liqp.nodes.LNode
import liqp.tags.Tag
import me.snoty.extension.error.fail
import org.koin.core.annotation.Single
import org.slf4j.Logger

@Single
class RandomNumberTagFactory : TagFactory {
	override fun createTag(logger: Logger) = RandomNumberTag()
}

class RandomNumberTag : Tag("random_number") {
	override fun render(context: TemplateContext, vararg nodes: LNode): Any {
		val args = nodes.map {
			it.render(context).toString().toLongOrNull()
		}

		val min = args.getOrNull(0) ?: 0
		val max = args.getOrNull(1) ?: 100

		if (min >= max) fail("random_number min must be less than max")

		return (min..max).random()
	}
}
