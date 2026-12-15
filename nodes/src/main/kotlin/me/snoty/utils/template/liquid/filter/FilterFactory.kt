package me.snoty.utils.template.liquid.filter

import liqp.filters.Filter
import org.koin.core.component.KoinComponent
import org.slf4j.Logger

interface FilterFactory : KoinComponent {
	fun createFilter(logger: Logger): Filter
}
