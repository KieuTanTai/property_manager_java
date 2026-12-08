import {getSessionAccessToken} from "@/api/authHeaders"
import type {RealtimeNotificationPayload} from "@/types/tickets"

const HUB_PATH = "/hubs/notifications"
const RECORD_SEPARATOR = "\u001e"
const HANDSHAKE = JSON.stringify({protocol: "json", version: 1}) + RECORD_SEPARATOR
const PING = JSON.stringify({type: 6}) + RECORD_SEPARATOR
const CLOSE = JSON.stringify({type: 7}) + RECORD_SEPARATOR
const PING_INTERVAL_MS = 15_000
const MAX_RECONNECT_DELAY_MS = 30_000

export function subscribeToNotifications(
    onNotification: (payload: RealtimeNotificationPayload) => void,
    onError: (message: string) => void,
): () => void {
    if (!getSessionAccessToken() || typeof window === "undefined" || typeof WebSocket === "undefined") {
        return () => undefined
    }

    let disposed = false
    let socket: WebSocket | null = null
    let reconnectTimer: ReturnType<typeof setTimeout> | null = null
    let pingTimer: ReturnType<typeof setInterval> | null = null
    let reconnectAttempt = 0
    let hasConnected = false
    let reportedInitialError = false

    const clearTimers = () => {
        if (reconnectTimer !== null) clearTimeout(reconnectTimer)
        if (pingTimer !== null) clearInterval(pingTimer)
        reconnectTimer = null
        pingTimer = null
    }

    const connect = () => {
        if (disposed) return
        const token = getSessionAccessToken()
        if (!token) return

        const url = new URL(HUB_PATH, window.location.href)
        url.protocol = window.location.protocol === "https:" ? "wss:" : "ws:"
        url.searchParams.set("access_token", token)

        let handshakeAccepted = false
        try {
            socket = new WebSocket(url)
        } catch {
            scheduleReconnect()
            return
        }
        const currentSocket = socket

        currentSocket.onopen = () => {
            if (disposed || currentSocket !== socket) return
            currentSocket.send(HANDSHAKE)
            pingTimer = setInterval(() => {
                if (currentSocket.readyState === WebSocket.OPEN && handshakeAccepted) {
                    currentSocket.send(PING)
                }
            }, PING_INTERVAL_MS)
        }

        currentSocket.onmessage = (event: MessageEvent<unknown>) => {
            if (typeof event.data !== "string") return
            for (const record of event.data.split(RECORD_SEPARATOR)) {
                if (!record.trim()) continue
                let frame: {
                    type?: number
                    target?: string
                    arguments?: unknown[]
                    error?: string
                }
                try {
                    frame = JSON.parse(record) as typeof frame
                } catch {
                    continue
                }

                if (frame.error) {
                    onError(`REALTIME_PROTOCOL_ERROR: ${frame.error}`)
                    currentSocket.close(1002, "Hub protocol error")
                    return
                }
                if (frame.type === 1 && frame.target === "ReceiveNotification") {
                    const payload = frame.arguments?.[0]
                    if (payload && typeof payload === "object") {
                        onNotification(payload as RealtimeNotificationPayload)
                    }
                } else if (frame.type === undefined) {
                    // The server acknowledges the JSON hub handshake with an empty object.
                    handshakeAccepted = true
                    hasConnected = true
                    reportedInitialError = false
                    reconnectAttempt = 0
                }
            }
        }

        currentSocket.onerror = () => {
            // The close event performs cleanup and reconnect scheduling.
        }

        currentSocket.onclose = () => {
            if (currentSocket !== socket) return
            clearTimers()
            socket = null
            if (!disposed) {
                if (!hasConnected && !reportedInitialError) {
                    onError("REALTIME_UNAVAILABLE: Không thể kết nối thông báo thời gian thực.")
                    reportedInitialError = true
                }
                scheduleReconnect()
            }
        }
    }

    function scheduleReconnect() {
        if (disposed || reconnectTimer !== null) return
        const delay = Math.min(1_000 * 2 ** reconnectAttempt, MAX_RECONNECT_DELAY_MS)
        reconnectAttempt += 1
        reconnectTimer = setTimeout(() => {
            reconnectTimer = null
            connect()
        }, delay)
    }

    connect()

    return () => {
        disposed = true
        clearTimers()
        if (socket?.readyState === WebSocket.OPEN) {
            try {
                socket.send(CLOSE)
            } catch {
                // The socket may have closed while the component was unmounting.
            }
        }
        socket?.close(1000, "Client unsubscribed")
        socket = null
    }
}