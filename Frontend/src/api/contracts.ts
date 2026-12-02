import type {CursorPage} from "@/types/identity"
import type {
    ConsultationRequest,
    ContactInfoModel,
    ContactInfoRequest,
    ContractModel,
    ContractViolationModel,
    CreateContractRequest,
    MonthlyInvoiceModel,
    ReceiptModel,
    RegulationModel,
    UpdateContractRequest
} from "@/types/contracts"
import {APP_SETTINGS} from "@/config/appSettings"
import {createApiHeaders} from "@/api/authHeaders"

const base = (import.meta.env.VITE_API_BASE_URL || "/api").replace(/\/$/, "")
const baseReqPageItemsLoaded = String(APP_SETTINGS.pagination.defaultPageLoaded * APP_SETTINGS.pagination.defaultPageSize)
const maxPageLoaded = String(APP_SETTINGS.pagination.maxPageLoaded * APP_SETTINGS.pagination.defaultPageSize);

async function request<T>(path: string, init?: RequestInit, includeAccessToken = true): Promise<T> {
    let response: Response
    try {
        response = await fetch(`${base}${path}`, {
            ...init,
            headers: createApiHeaders(
                { ...(init?.body ? {"Content-Type": "application/json"} : {}), ...init?.headers },
                includeAccessToken,
            ),
        })
    } catch (error) {
        if (error instanceof DOMException && error.name === "AbortError") throw error
        throw new Error(`Không thể kết nối Gateway API tại ${base}; kiểm tra Gateway và HTTPS.`)
    }
    if (!response.ok) {
        const detail = await response.text()
        if (response.status === 404 && /no (contracts|regulations|violations|invoices|receipts) found/i.test(detail)) {
            if (path.startsWith("/Contract") || path.startsWith("/Violation") || path.startsWith("/Regulation") || path.startsWith("/Invoice")) {
                return {items: [], nextCursor: null, isHasMore: false} as T
            }
            return [] as T
        }
        throw new Error(detail || `Gateway API trả về HTTP ${response.status}.`)
    }
    if (response.status === 204) return undefined as T
    const contentType = response.headers.get("content-type") ?? ""
    if (!contentType.toLowerCase().includes("application/json")) {
        const detail = (await response.text()).slice(0, 200)
        throw new Error(`Contract API trả về nội dung không phải JSON (HTTP ${response.status}). Kiểm tra route/proxy ContactInfo. ${detail}`)
    }
    try {
        return await response.json() as T
    } catch {
        throw new Error("Contract API trả về JSON không hợp lệ.")
    }
}

function fromApiEnum(value: string): string {
    return value.toLowerCase().split("_").filter(Boolean)
        .map((part) => part[0].toUpperCase() + part.slice(1)).join("")
}

function toApiEnum(value: string): string {
    return value.replace(/([a-z0-9])([A-Z])/g, "$1_$2").toUpperCase()
}

function fromApiInvoice(invoice: MonthlyInvoiceModel): MonthlyInvoiceModel {
    return {...invoice, invoiceStatus: fromApiEnum(invoice.invoiceStatus) as MonthlyInvoiceModel["invoiceStatus"]}
}

function fromApiContract(contract: ContractModel): ContractModel {
    return {
        ...contract,
        contractStatus: fromApiEnum(contract.contractStatus) as ContractModel["contractStatus"],
        contractInvoices: (contract.contractInvoices ?? []).map(fromApiInvoice),
    }
}

function regulationRequest(body: Omit<RegulationModel, "regulationId" | "regulationCreatedAt" | "regulationUpdatedAt">) {
    return {
        name: body.regulationName,
        description: body.regulationDescription,
        fineAmount: body.regulationFineAmount,
        active: body.regulationIsActive,
    }
}

function contactRequest(body: ContactInfoRequest) {
    return {
        email: body.contactInfoEmail,
        phone: body.contactInfoPhone,
        address: body.contactInfoAddress,
        socialLink: body.contactSocialLink,
    }
}

export const contractApi = {
    contracts(cursor: string | null, signal?: AbortSignal) {
        const query = new URLSearchParams({
            pageSize: baseReqPageItemsLoaded,
            isGetViolations: "true",
            isGetInvoices: "true"
        })
        if (cursor) query.set("cursor", cursor)
        return request<CursorPage<ContractModel>>(`/Contract?${query}`, {signal}).then((page) => ({
            ...page,
            items: page.items.map(fromApiContract),
        }))
    },
    regulations(cursor: string | null = null) {
        const query = new URLSearchParams({pageSize: maxPageLoaded})
        if (cursor) query.set("cursor", cursor)
        return request<CursorPage<RegulationModel>>(`/Regulation?${query}`)
    },
    createRegulation(body: Omit<RegulationModel, "regulationId" | "regulationCreatedAt" | "regulationUpdatedAt">) {
        return request<RegulationModel>("/Regulation", {method: "POST", body: JSON.stringify(regulationRequest(body))})
    },
    updateRegulation(id: string, body: Omit<RegulationModel, "regulationId" | "regulationCreatedAt" | "regulationUpdatedAt">) {
        return request<RegulationModel>(`/Regulation/${encodeURIComponent(id)}`, {
            method: "PUT",
            body: JSON.stringify(regulationRequest(body))
        })
    },
    deleteRegulation(id: string) {
        return request<void>(`/Regulation/${encodeURIComponent(id)}`, {method: "DELETE"})
    },
    violations(cursor: string | null = null, pageSize = APP_SETTINGS.pagination.defaultPageSize, signal?: AbortSignal) {
        const query = new URLSearchParams({pageSize: String(pageSize)})
        if (cursor) query.set("cursor", cursor)
        return request<CursorPage<ContractViolationModel>>(`/Violation?${query}`, {signal})
    },
    createViolation(body: {
        contractId: string;
        violationContent: string;
        violationPenaltyAmount: number;
        violationDate: string;
        violationDueDate: string
    }) {
        return request<ContractViolationModel>("/Violation", {
            method: "POST",
            body: JSON.stringify({
                contractId: body.contractId,
                content: body.violationContent,
                penaltyAmount: body.violationPenaltyAmount,
                violationDate: body.violationDate,
                dueDate: body.violationDueDate,
            }),
        })
    },
    updateViolation(id: string, body: {
        contractId: string;
        violationContent: string;
        violationPenaltyAmount: number;
        violationDate: string;
        violationDueDate: string;
        violationIsResolved: boolean
    }) {
        return request<ContractViolationModel>(`/Violation/${id}`, {
            method: "PUT",
            body: JSON.stringify({
                contractId: body.contractId,
                content: body.violationContent,
                penaltyAmount: body.violationPenaltyAmount,
                violationDate: body.violationDate,
                dueDate: body.violationDueDate,
                resolved: body.violationIsResolved,
            }),
        })
    },
    deleteViolation(id: string) {
        return request<void>(`/Violation/${id}`, {method: "DELETE"})
    },
    contactInfos() {
        return request<ContactInfoModel[]>("/Contact")
    },
    sendConsultationRequest(body: ConsultationRequest) {
        return request<{ recipientEmail: string }>("/Contact/consultation", {
            method: "POST",
            body: JSON.stringify(body),
        }, false)
    },
    createContactInfo(body: ContactInfoRequest) {
        return request<ContactInfoModel>("/Contact", {method: "POST", body: JSON.stringify(contactRequest(body))})
    },
    updateContactInfo(id: string, body: ContactInfoRequest) {
        return request<ContactInfoModel>(`/Contact/${id}`, {method: "PUT", body: JSON.stringify(contactRequest(body))})
    },
    deleteContactInfo(id: string) {
        return request<void>(`/Contact/${id}`, {method: "DELETE"})
    },
    createContract(body: CreateContractRequest) {
        return request<ContractModel>("/Contract", {method: "POST", body: JSON.stringify(body)}).then(fromApiContract)
    },
    updateContract(id: string, body: UpdateContractRequest) {
        return request<ContractModel>(`/Contract/${id}`, {
            method: "PUT",
            body: JSON.stringify({...body, status: toApiEnum(body.status)}),
        }).then(fromApiContract)
    },
    invoices(cursor: string | null = null, signal?: AbortSignal) {
        const query = new URLSearchParams({pageSize: maxPageLoaded, isGetDetails: "true", isGetReceipt: "true"})
        if (cursor) query.set("cursor", cursor)
        return request<CursorPage<MonthlyInvoiceModel>>(`/Invoice?${query}`, {signal}).then((page) => ({
            ...page,
            items: page.items.map(fromApiInvoice),
        }))
    },
    createInvoice(body: {
        invoiceId: string
        contractId: string
        paymentDate: string
        dueDate: string
        totalAmount: number
        status: MonthlyInvoiceModel["invoiceStatus"]
        details: Array<{
            premiseId: string
            rentalPrice: number
            electricityFee: number
            waterFee: number
            garbageFee: number
        }>
    }) {
        return request<MonthlyInvoiceModel>("/Invoice", {
            method: "POST",
            body: JSON.stringify({...body, status: toApiEnum(body.status)}),
        }).then(fromApiInvoice)
    },
    updateInvoice(invoiceId: string, body: {
        contractId: string
        paymentDate: string
        dueDate: string
        totalAmount: number
        status: MonthlyInvoiceModel["invoiceStatus"]
        details?: Array<{
            detailId: number
            premiseId: string
            rentalPrice: number
            electricityFee: number
            waterFee: number
            garbageFee: number
        }>
    }) {
        return request<MonthlyInvoiceModel>(`/Invoice/${encodeURIComponent(invoiceId)}`, {
            method: "PUT",
            body: JSON.stringify({...body, status: toApiEnum(body.status)}),
        }).then(fromApiInvoice)
    },
    receipts(signal?: AbortSignal) {
        return request<ReceiptModel[]>("/Receipt", {signal})
    },
    createReceipt(body: {
        invoiceId: string
        createdByAccountId: string
        paymentMethod: "VnPay" | "Bank" | "Cash"
        amount: number
        paymentDate: string
        transactionReference: string | null
        gatewayTransactionNumber: string | null
        transactionInfo: string | null
        bankName: string | null
    }) {
        return request<ReceiptModel>("/Receipt", {method: "POST", body: JSON.stringify(body)})
    },
    updateReceipt(receiptId: string, invoiceId: string, body: {
        paymentDate: string
        amount: number
        transactionInfo: string | null
    }) {
        return request<ReceiptModel>(
            `/Receipt/${encodeURIComponent(receiptId)}/invoice/${encodeURIComponent(invoiceId)}`,
            {method: "PUT", body: JSON.stringify(body)},
        )
    },
}
