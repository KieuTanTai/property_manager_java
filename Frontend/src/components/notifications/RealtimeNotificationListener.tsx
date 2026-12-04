import {useEffect, useState} from "react"
import {HubConnectionBuilder, HttpTransportType, LogLevel} from "@microsoft/signalr"
import {
    REALTIME_NOTIFICATION_EVENT,
    type NotificationType,
    type RealtimeNotificationEvent
} from "@/api/ticketAndNotification"
import type {UserSession} from "@/types/session"

const notificationLabel: Record<NotificationType, string> = {
    Violation: "Vi phạm",
    Ticket: "Yêu cầu",
    Other: "Khác"
}

export function RealtimeNotificationListener({session}: { session: UserSession | null }) {
    const [notification, setNotification] = useState<RealtimeNotificationEvent | null>(null)

    useEffect(() => {
        if (!session?.accessToken) {
            setNotification(null)
            return
        }

        let disposed = false
        const connection = new HubConnectionBuilder()
            .withUrl("/hubs/notifications", {
                accessTokenFactory: () => session.accessToken,
                transport: HttpTransportType.WebSockets,
                skipNegotiation: true,
            })
            .withAutomaticReconnect()
            .configureLogging(LogLevel.Warning)
            .build()

        connection.on("ReceiveNotification", (payload: {
            notificationId?: string
            notificationContent?: string
            notificationType?: NotificationType
            notificationCreatedAt?: string
        }) => {
            if (disposed) return
            const event: RealtimeNotificationEvent = {
                notificationId: payload.notificationId ?? "",
                content: payload.notificationContent ?? "Bạn vừa nhận một thông báo mới.",
                type: payload.notificationType ?? "Other",
                createdAt: payload.notificationCreatedAt ?? new Date().toISOString(),
            }
            setNotification(event)
            window.dispatchEvent(new CustomEvent<RealtimeNotificationEvent>(REALTIME_NOTIFICATION_EVENT, {
                detail: event
            }))
        })

        void connection.start().catch((cause: unknown) => {
            if (!disposed) {
                console.warn("Could not start the realtime notification connection.",
                    cause instanceof Error ? cause.name : "Unknown error")
            }
        })

        return () => {
            disposed = true
            connection.off("ReceiveNotification")
            void connection.stop()
        }
    }, [session?.accountId, session?.accessToken])

    useEffect(() => {
        if (!notification) return
        const timer = window.setTimeout(() => setNotification(null), 7000)
        return () => window.clearTimeout(timer)
    }, [notification])

    if (!notification) return null

    return <aside
        role="status"
        aria-live="polite"
        className="fixed right-6 top-20 z-[70] w-[min(380px,calc(100vw-3rem))] rounded-xl border border-blue-200 bg-white p-4 shadow-2xl"
    >
        <div className="flex items-start gap-3">
            <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-blue-600 text-white">
                <span className="material-symbols-outlined text-xl" aria-hidden="true">notifications_active</span>
            </div>
            <div className="min-w-0 flex-1">
                <div className="flex items-center justify-between gap-3">
                    <p className="text-sm font-bold text-slate-900">Bạn có thông báo mới</p>
                    <button
                        type="button"
                        aria-label="Đóng thông báo popup"
                        onClick={() => setNotification(null)}
                        className="text-lg leading-none text-slate-400 hover:text-slate-700"
                    >
                        &times;
                    </button>
                </div>
                <p className="mt-1 text-sm text-slate-700">{notification.content}</p>
                <div className="mt-2 flex items-center gap-2 text-xs text-slate-500">
                    <span className="rounded-md bg-violet-50 px-2 py-1 font-semibold text-violet-700">
                        {notificationLabel[notification.type]}
                    </span>
                    <span>{new Date(notification.createdAt).toLocaleString("vi-VN")}</span>
                </div>
            </div>
        </div>
    </aside>
}
