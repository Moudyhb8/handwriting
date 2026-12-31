package com.handscript.app.auth

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Only for POST /auth/v1/token?grant_type=id_token. Never persist or log this body. */
internal fun googleGrant(idToken: String, rawNonce: String) = buildJsonObject {
    require(idToken.isNotBlank() && rawNonce.isNotBlank())
    put("provider", "google")
    put("id_token", idToken)
    put("nonce", rawNonce)
}
