import type {MonthlyInvoiceModel} from "@/types/contracts"

export function normalizedInvoiceStatus(invoice: MonthlyInvoiceModel): string {
    return String(invoice.invoiceStatus ?? "").replace(/[\s_-]/g, "").toLowerCase()
}

export function invoiceReceivedAmount(invoice: MonthlyInvoiceModel): number {
    if (normalizedInvoiceStatus(invoice) !== "paid") return 0
    const receiptAmount = invoice.invoiceReceipt?.receiptAmount
    if (receiptAmount !== null && receiptAmount !== undefined) {
        const amount = Number(receiptAmount)
        return Number.isFinite(amount) ? amount : 0
    }
    const invoiceAmount = Number(invoice.invoiceTotalAmount ?? 0)
    return Number.isFinite(invoiceAmount) ? invoiceAmount : 0
}

export function invoiceReceivedAt(invoice: MonthlyInvoiceModel): string | null {
    if (normalizedInvoiceStatus(invoice) !== "paid") return null
    return invoice.invoiceReceipt?.receiptPaymentDate ?? invoice.invoicePaymentDate ?? null
}

export function invoiceDueMonth(invoice: MonthlyInvoiceModel): string | null {
    return monthKey(invoice.invoiceDueDate)
}

export function invoiceReceivedMonth(invoice: MonthlyInvoiceModel): string | null {
    return monthKey(invoiceReceivedAt(invoice))
}

export function monthKey(value: string | null | undefined): string | null {
    if (!value) return null
    const datePart = value.slice(0, 10)
    if (!/^\d{4}-\d{2}-\d{2}$/.test(datePart)) return null
    const date = new Date(`${datePart}T00:00:00`)
    if (Number.isNaN(date.getTime())) return null
    return datePart.slice(0, 7)
}

export function invoiceIsOverdue(invoice: MonthlyInvoiceModel, now = new Date()): boolean {
    const status = normalizedInvoiceStatus(invoice)
    if (status === "overdue") return true
    if (status !== "unpaid" || !invoice.invoiceDueDate) return false
    const dueDate = monthKey(invoice.invoiceDueDate)
    if (!dueDate) return false
    const day = invoice.invoiceDueDate.slice(0, 10)
    const today = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, "0")}-${String(now.getDate()).padStart(2, "0")}`
    return day < today
}
