package me.snoty.node.untis.request

import kotlinx.serialization.Serializable
import me.snoty.node.untis.UntisApiConstants
import me.snoty.node.untis.UntisPayload
import me.snoty.node.untis.UntisRequest
import me.snoty.node.untis.WebUntisAPI
import me.snoty.node.untis.WebUntisSettings
import me.snoty.node.untis.helpers.toUserParams
import me.snoty.node.untis.model.UntisDate
import me.snoty.node.untis.model.UntisExam
import me.snoty.node.untis.model.UntisUserData
import me.snoty.node.untis.param.ExamParams
import me.snoty.node.untis.request
import java.time.LocalDate

suspend fun WebUntisAPI.getExams(userSettings: WebUntisSettings, userData: UntisUserData): List<UntisExam> {
	// will be moved to database as this information is static
	val request = UntisRequest(
		userSettings,
		UntisPayload {
			method = UntisApiConstants.Method.GET_EXAMS
			val userParams = userSettings.toUserParams()
			param(
				ExamParams(
					id = userData.id,
					type = userData.type,
					startDate = UntisDate(LocalDate.now()),
					endDate = UntisDate(LocalDate.now().plusMonths(6)),
					auth = userParams.auth,
				),
			)
		},
	)

	@Serializable
	data class ExamsResponse(val exams: List<UntisExam>)

	return request<ExamsResponse>(request).exams
}
