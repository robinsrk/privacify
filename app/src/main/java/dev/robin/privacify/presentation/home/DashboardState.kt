package dev.robin.privacify.presentation.home

data class DashboardUiState(
	val privacyScore: Int = 100,
	val statusSubtitle: String = "System integrity verified. No unauthorized access detected.",
	val totalApps: Int = 0,
	val totalPermissions: Int = 0,
	val highRiskCount: Int = 0,
	val mediumRiskCount: Int = 0,
	val micAccessCount: Int = 0,
	val cameraAccessCount: Int = 0,
	val locationAccessCount: Int = 0,
	val lockdownEnabled: Boolean = false,
	val micDisabled: Boolean = false,
	val cameraDisabled: Boolean = false,
	val locationDisabled: Boolean = false,
	val isRooted: Boolean = false,
	val isScanning: Boolean = false,
	val shellType: String = "auto",
	val automationEnabled: Boolean = false,
	val weeklyHits: List<Int> = List(7) { 0 },
	val monthlyScores: List<Int> = List(30) { 0 },
	val micToday: Int = 0,
	val cameraToday: Int = 0,
	val locationToday: Int = 0
)

enum class QuickAction {
	Lockdown,
	MicKill,
	CameraKill,
	LocationKill
}
