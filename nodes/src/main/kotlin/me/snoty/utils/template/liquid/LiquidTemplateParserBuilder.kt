package me.snoty.utils.template.liquid

import liqp.TemplateParser
import me.snoty.extension.error.fail
import me.snoty.extension.injection.getFromAllScopes
import me.snoty.utils.template.liquid.filter.FilterFactory
import me.snoty.utils.template.liquid.tag.TagFactory
import org.koin.core.Koin
import org.koin.core.annotation.Single
import org.slf4j.LoggerFactory

@Single
class LiquidTemplateParserBuilder(private val koin: Koin) {
	private val logger = LoggerFactory.getLogger(this::class.java)

	fun buildLiquidTemplateParser(): TemplateParser = TemplateParser.Builder()
		.apply {
			koin
				.getFromAllScopes<FilterFactory>()
				.forEach {
					withFilter(it.createFilter(logger))
				}
			koin
				.getFromAllScopes<TagFactory>()
				.forEach {
					withTag(it.createTag(logger))
				}
		}
		.withNameResolver {
			fail(
				type = "template.include",
				title = "Including files is not supported",
				description = "Attempted to access '$it'",
				graceful = false,
			)
		}
		.build()
}
