package me.snoty.backend.database.sql

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import me.snoty.backend.test.getClassNameFromBlock
import org.jetbrains.exposed.v1.jdbc.Database
import javax.sql.DataSource

object SQLiteTest : TestDatabaseProvider {
	override fun getConnections(block: Database.() -> Unit): Pair<Database, DataSource> {
		val config = HikariConfig().apply {
			val name = getClassNameFromBlock(block)
			jdbcUrl = "jdbc:sqlite:file:/${name}?vfs=memdb"
			schema = ""
		}
		val dataSource = HikariDataSource(config)
		val database = Database.connect(dataSource)
		return database to dataSource
	}

	override fun getSchema(dataSource: DataSource) = null
}
