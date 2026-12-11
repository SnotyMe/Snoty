package me.snoty.node.mail.smtp

import me.snoty.backend.mail.MailSendRequest
import me.snoty.backend.mail.impl.smtp.SmtpMailService
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.NodeOutput
import me.snoty.node.Icon
import me.snoty.node.NodeHandleContext
import me.snoty.node.NodeHandler
import me.snoty.node.RegisterNode
import me.snoty.node.metadata.NodeStereotype
import me.snoty.node.NodeWithSettings
import me.snoty.node.mail.MailInput
import org.koin.core.annotation.Single

@RegisterNode(
	name = "smtp",
	displayName = "SMTP",
	icon = Icon(name = "lucide-mail"),
	settingsType = SmtpSettings::class,
	inputType = MailInput::class,
	stereotype = NodeStereotype.END,
)
@Single
class SmtpNodeHandler : NodeHandler {
	context(_: NodeHandleContext)
	override suspend fun process(node: NodeWithSettings, input: NodeInput): NodeOutput {
		val settings = node.settings as SmtpSettings
		val smtpConfig = settings.toConfiguration()
		val service = SmtpMailService(smtpConfig)

		val mails = input.map { it.get<MailSendRequest>() }

		service.send(mails = mails, to = settings.to, mimeType = settings.mimeType)

		return emptyList()
	}
}
