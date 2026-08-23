package com.bradguard.common

/**
 * Shared constants for the BradGuard Child <-> BradGuard Parent wire protocol.
 * Both apps talk plain HTTP over the private Tailscale network only - there is
 * no cloud relay. Every request must carry [AUTH_HEADER] with the shared
 * pairing token or it is rejected.
 */
object Protocol {
    const val CHILD_DEFAULT_PORT = 8787
    const val PARENT_DEFAULT_PORT = 8788

    const val AUTH_HEADER = "X-BradGuard-Token"

    // Routes served by the child device (polled/commanded by the parent app).
    const val ROUTE_STATUS = "/api/status"
    const val ROUTE_SUMMARY_TODAY = "/api/summary/today"
    const val ROUTE_MESSAGES_TODAY = "/api/messages/today"
    const val ROUTE_ALERTS = "/api/alerts"
    const val ROUTE_KILL = "/api/kill"
    const val ROUTE_RESTORE = "/api/restore"

    // Routes served by the parent device (pushed to by the child app).
    const val ROUTE_PUSH_ALERT = "/api/alert"
    const val ROUTE_PUSH_SUMMARY = "/api/summary"
}
