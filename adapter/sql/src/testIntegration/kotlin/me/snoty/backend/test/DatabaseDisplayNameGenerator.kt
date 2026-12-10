package me.snoty.backend.test

import me.snoty.backend.database.sql.testDatabaseName
import org.junit.jupiter.api.DisplayNameGenerator
import java.lang.reflect.Method

class DatabaseDisplayNameGenerator : DisplayNameGenerator.Standard() {
	private val prefix = "[$testDatabaseName] "

	override fun generateDisplayNameForMethod(enclosingClassNames: List<Class<*>>, testClass: Class<*>, testMethod: Method): String =
		prefix + super.generateDisplayNameForMethod(enclosingClassNames, testClass, testMethod)
}
