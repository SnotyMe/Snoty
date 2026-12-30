package me.snoty.node.untis.request

import kotlinx.serialization.Serializable
import me.snoty.node.untis.UntisApiConstants
import me.snoty.node.untis.UntisPayload
import me.snoty.node.untis.UntisRequest
import me.snoty.node.untis.WebUntisAPI
import me.snoty.node.untis.WebUntisSettings
import me.snoty.node.untis.helpers.toUserParams
import me.snoty.node.untis.model.UntisMasterData
import me.snoty.node.untis.model.UntisUserData
import me.snoty.node.untis.request

suspend fun WebUntisAPI.getUserData(userSettings: WebUntisSettings): UntisUserData =
	getUserAndMasterData(userSettings).userData

@Serializable
data class UserDataResponse(val userData: UntisUserData, val masterData: UntisMasterData)

suspend fun WebUntisAPI.getUserAndMasterData(userSettings: WebUntisSettings): UserDataResponse {
	val request = UntisRequest(
		userSettings,
		UntisPayload {
			method = UntisApiConstants.Method.GET_USER_DATA
			param(userSettings.toUserParams())
		},
	)

	return request<UserDataResponse>(request)
}
