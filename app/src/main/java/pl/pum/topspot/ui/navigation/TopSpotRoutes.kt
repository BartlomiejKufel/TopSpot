package pl.pum.topspot.ui.navigation

object TopSpotRoutes {
    const val LOGIN = "login"
    const val REGISTER = "register"

    const val MAP = "map"
    const val SPOTS_LIST = "spots_list"
    const val PROFILE = "profile"

    const val SPOT_DETAIL = "spot_detail/{spotId}"
    const val SPOT_FORM = "spot_form?spotId={spotId}&lat={lat}&lng={lng}"
    const val QR_SCANNER = "qr_scanner"

    fun spotDetail(spotId: Long): String = "spot_detail/$spotId"

    fun spotFormNew(latitude: Double, longitude: Double): String =
        "spot_form?spotId=-1&lat=$latitude&lng=$longitude"

    fun spotFormEdit(spotId: Long): String =
        "spot_form?spotId=$spotId&lat=0.0&lng=0.0"

    val bottomBarRoutes = setOf(MAP, SPOTS_LIST, PROFILE)
}
