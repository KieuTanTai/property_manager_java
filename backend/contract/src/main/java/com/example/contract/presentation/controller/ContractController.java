package com.example.contract.presentation.controller;

import com.example.contract.application.usecase.ContractManagementUseCase;
import com.example.contract.infrastructure.ConsultationRateLimiter;
import com.example.contract.model.*;
import com.example.contract.presentation.dto.*;
import com.example.shared.enums.EReceiptPaymentMethod;
import com.example.shared.persistence.record.RecordBaseCursorPage;
import org.springframework.beans.factory.annotation.Value;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

@RestController
@RequestMapping({"/api/contract", "/api"})
public class ContractController {

    private final ContractManagementUseCase contractUseCases;
    private final ConsultationRateLimiter consultationRateLimiter;
    private final String internalApiKey;

    public ContractController(
            ContractManagementUseCase contractUseCases,
            ConsultationRateLimiter consultationRateLimiter,
            @Value("${internal-api.key:}") String internalApiKey) {
        this.contractUseCases = contractUseCases;
        this.consultationRateLimiter = consultationRateLimiter;
        this.internalApiKey = internalApiKey;
    }

    @GetMapping({"/contracts", "/Contract"})
    public RecordBaseCursorPage<ContractDto> getContracts(
            @RequestParam(required = false) UUID cursor,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(defaultValue = "true") boolean isGetViolations,
            @RequestParam(defaultValue = "true") boolean isGetInvoices) {
        return contractPage(cursor, pageSize, null, isGetViolations, isGetInvoices);
    }

    @GetMapping({"/contracts/{id}", "/Contract/{id}"})
    public ResponseEntity<ContractDto> getContract(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "true") boolean isGetViolations,
            @RequestParam(defaultValue = "true") boolean isGetInvoices) {
        return contractUseCases.getContract(id)
                .map(contract -> ResponseEntity.ok(
                        ContractApiMapper.from(contract, isGetViolations, isGetInvoices)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping({"/contracts/status/{status}", "/Contract/status/{status}"})
    public RecordBaseCursorPage<ContractDto> getByStatus(
            @PathVariable String status,
            @RequestParam(required = false) UUID cursor,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(defaultValue = "true") boolean isGetViolations,
            @RequestParam(defaultValue = "true") boolean isGetInvoices) {
        return contractPage(cursor, pageSize, parseContractStatus(status), isGetViolations, isGetInvoices);
    }

    @PostMapping({"/contracts", "/Contract"})
    public ResponseEntity<ContractDto> addContract(
            @Valid @RequestBody ContractRequest request) {
        ContractModel contract = new ContractModel(
                request.accountId(),
                request.deposit(),
                request.rentalPrice(),
                request.premiseReturnDate());
        ContractModel saved = contractUseCases.createContract(
                contract, request.regulationIds(), request.premiseIds());
        return ResponseEntity.status(HttpStatus.CREATED).body(ContractApiMapper.from(saved));
    }

    @PutMapping({"/contracts/{id}", "/Contract/{id}"})
    public ContractDto updateContract(
            @PathVariable UUID id,
            @Valid @RequestBody ContractRequest request) {
        ContractModel updated = contractUseCases.updateContract(
                id,
                request.accountId(),
                request.deposit(),
                request.rentalPrice(),
                request.premiseReturnDate(),
                request.status() == null ? null : parseContractStatus(request.status()),
                request.terminationDate(),
                request.regulationIds());
        return ContractApiMapper.from(updated);
    }

    @DeleteMapping({"/contracts/{id}", "/Contract/{id}"})
    public ContractDto terminateContract(
            @PathVariable UUID id,
            @RequestParam LocalDateTime terminationDate) {
        return ContractApiMapper.from(contractUseCases.terminateContract(id, terminationDate));
    }

    @PostMapping({"/{id}/customer-pending-action", "/Contract/{id}/customer-pending-action"})
    public ContractDto handleCustomerPendingContractAction(
            @PathVariable UUID id,
            @Valid @RequestBody CustomerPendingContractActionRequest request,
            @RequestHeader(value = "X-Authenticated-Account-Id", required = false) UUID accountId,
            @RequestHeader(value = "X-Internal-Gateway-Key", required = false) String suppliedKey) {
        if (internalApiKey.isBlank() || !internalApiKey.equals(suppliedKey)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        if (accountId == null || new UUID(0, 0).equals(accountId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid account id is required.");
        }
        return ContractApiMapper.from(contractUseCases.handleCustomerPendingContractAction(
                id, accountId, request.action()));
    }

    @GetMapping({"/regulations", "/Regulation"})
    public RecordBaseCursorPage<RegulationDto> getRegulations(
            @RequestParam(required = false) UUID cursor,
            @RequestParam(defaultValue = "20") int pageSize) {
        return regulationPage(cursor, pageSize, null);
    }

    @GetMapping({"/regulations/{id}", "/Regulation/{id}"})
    public RegulationDto getRegulation(@PathVariable UUID id) {
        return ContractApiMapper.from(contractUseCases.getRegulation(id));
    }

    @GetMapping({"/regulations/active/{active}", "/Regulation/status/{active}"})
    public RecordBaseCursorPage<RegulationDto> getRegulationsByActive(
            @PathVariable boolean active,
            @RequestParam(required = false) UUID cursor,
            @RequestParam(defaultValue = "20") int pageSize) {
        return regulationPage(cursor, pageSize, active);
    }

    @GetMapping({"/regulations/by-name", "/Regulation/by-name"})
    public RegulationDto getRegulationByName(@RequestParam String regulationName) {
        return ContractApiMapper.from(contractUseCases.getRegulationByName(regulationName));
    }

    @PostMapping({"/regulations", "/Regulation"})
    public ResponseEntity<RegulationDto> addRegulation(
            @Valid @RequestBody RegulationRequest request) {
        RegulationModel regulation = new RegulationModel(
                request.name(),
                request.description(),
                request.fineAmount(),
                request.active() == null || request.active());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ContractApiMapper.from(contractUseCases.createRegulation(regulation)));
    }

    @PutMapping({"/regulations/{id}", "/Regulation/{id}"})
    public RegulationDto updateRegulation(
            @PathVariable UUID id,
            @Valid @RequestBody RegulationRequest request) {
        RegulationModel changes = new RegulationModel(
                request.name(),
                request.description(),
                request.fineAmount(),
                request.active() == null || request.active());
        return ContractApiMapper.from(contractUseCases.updateRegulation(id, changes));
    }

    @DeleteMapping({"/regulations/{id}", "/Regulation/{id}"})
    public ResponseEntity<Void> deleteRegulation(@PathVariable UUID id) {
        contractUseCases.deactivateRegulation(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping({"/violations", "/Violation"})
    public RecordBaseCursorPage<ViolationDto> getViolations(
            @RequestParam(required = false) UUID cursor,
            @RequestParam(defaultValue = "20") int pageSize) {
        return cursorPage(
                contractUseCases.getViolations(cursor, pageSize),
                pageSize,
                ContractViolationModel::getViolationId,
                ContractApiMapper::from);
    }

    @GetMapping({"/violations/{id}", "/Violation/{id}"})
    public ViolationDto getViolation(@PathVariable UUID id) {
        return ContractApiMapper.from(contractUseCases.getViolation(id));
    }

    @GetMapping({"/violations/contract/{contractId}", "/Violation/by-contract/{contractId}"})
    public List<ViolationDto> getContractViolations(@PathVariable UUID contractId) {
        return contractUseCases.getViolationsByContract(contractId).stream()
                .map(ContractApiMapper::from)
                .toList();
    }

    @GetMapping({"/violations/by-content", "/Violation/by-content"})
    public RecordBaseCursorPage<ViolationDto> violationsByContent(
            @RequestParam String violationContent,
            @RequestParam(required = false) UUID cursor,
            @RequestParam(defaultValue = "20") int pageSize) {
        return cursorPage(
                contractUseCases.getViolationsByContent(violationContent, cursor, pageSize),
                pageSize,
                ContractViolationModel::getViolationId,
                ContractApiMapper::from);
    }

    @GetMapping({"/violations/by-date-range", "/Violation/by-date-range"})
    public RecordBaseCursorPage<ViolationDto> violationsByDateRange(
            @RequestParam LocalDateTime minViolationDate,
            @RequestParam LocalDateTime maxViolationDate,
            @RequestParam(required = false) UUID cursor,
            @RequestParam(defaultValue = "20") int pageSize) {
        return cursorPage(
                contractUseCases.getViolationsByDateRange(
                        minViolationDate, maxViolationDate, cursor, pageSize),
                pageSize,
                ContractViolationModel::getViolationId,
                ContractApiMapper::from);
    }

    @GetMapping({"/violations/status/{resolved}", "/Violation/status/{resolved}"})
    public RecordBaseCursorPage<ViolationDto> violationsByStatus(
            @PathVariable boolean resolved,
            @RequestParam(required = false) UUID cursor,
            @RequestParam(defaultValue = "20") int pageSize) {
        return cursorPage(
                contractUseCases.getViolationsByStatus(resolved, cursor, pageSize),
                pageSize,
                ContractViolationModel::getViolationId,
                ContractApiMapper::from);
    }

    @PostMapping({"/violations", "/Violation"})
    public ResponseEntity<ViolationDto> addViolation(
            @Valid @RequestBody ViolationRequest request) {
        ContractViolationModel violation = new ContractViolationModel(
                request.contractId(),
                request.content(),
                request.penaltyAmount(),
                request.violationDate() == null ? LocalDateTime.now() : request.violationDate(),
                request.dueDate() == null ? LocalDateTime.now().plusDays(7) : request.dueDate());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ContractApiMapper.from(contractUseCases.createViolation(violation)));
    }

    @PutMapping({"/violations/{id}", "/Violation/{id}"})
    public ViolationDto updateViolation(
            @PathVariable UUID id,
            @Valid @RequestBody ViolationRequest request) {
        return ContractApiMapper.from(contractUseCases.updateViolation(
                id,
                request.contractId(),
                request.content(),
                request.penaltyAmount(),
                request.violationDate(),
                request.dueDate(),
                Boolean.TRUE.equals(request.resolved())));
    }

    @DeleteMapping({"/violations/{id}", "/Violation/{id}"})
    public ResponseEntity<Void> deleteViolation(@PathVariable UUID id) {
        contractUseCases.deleteViolation(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping({"/invoices", "/Invoice"})
    public RecordBaseCursorPage<InvoiceDto> getInvoices(
            @RequestParam(required = false) UUID cursor,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(defaultValue = "true") boolean isGetDetails,
            @RequestParam(defaultValue = "true") boolean isGetReceipt) {
        return invoicePage(cursor, pageSize, null, isGetDetails, isGetReceipt);
    }

    @GetMapping({"/invoices/{id}", "/Invoice/{id}"})
    public InvoiceDto getInvoice(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "true") boolean isGetDetails,
            @RequestParam(defaultValue = "true") boolean isGetReceipt) {
        return ContractApiMapper.from(contractUseCases.getInvoice(id), isGetDetails, isGetReceipt);
    }

    @GetMapping({"/invoices/status/{status}", "/Invoice/status/{status}"})
    public RecordBaseCursorPage<InvoiceDto> invoicesByStatus(
            @PathVariable String status,
            @RequestParam(required = false) UUID cursor,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(defaultValue = "true") boolean isGetDetails,
            @RequestParam(defaultValue = "true") boolean isGetReceipt) {
        return invoicePage(cursor, pageSize, parseInvoiceStatus(status), isGetDetails, isGetReceipt);
    }

    @GetMapping("/invoices/contract/{contractId}")
    public List<InvoiceDto> invoicesByContract(@PathVariable UUID contractId) {
        return contractUseCases.getInvoicesByContract(contractId).stream()
                .map(ContractApiMapper::from)
                .toList();
    }

    @PostMapping({"/invoices", "/Invoice"})
    public ResponseEntity<InvoiceDto> addInvoice(
            @Valid @RequestBody InvoiceRequest request) {
        EInvoiceStatus status = request.status() == null
                ? EInvoiceStatus.UNPAID
                : parseInvoiceStatus(request.status());
        MonthlyInvoiceModel invoice = new MonthlyInvoiceModel(
                request.invoiceId(),
                request.contractId(),
                request.paymentDate(),
                request.dueDate(),
                request.totalAmount(),
                status);
        List<InvoiceDetailModel> invoiceDetails = request.details().stream()
                .map(detail -> toInvoiceDetail(invoice.getInvoiceId(), detail))
                .toList();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ContractApiMapper.from(contractUseCases.createInvoice(invoice, invoiceDetails)));
    }

    @PutMapping({"/invoices/{id}", "/Invoice/{id}"})
    public InvoiceDto updateInvoice(
            @PathVariable UUID id,
            @Valid @RequestBody InvoiceUpdateRequest request) {
        List<InvoiceDetailModel> invoiceDetails = request.details() == null
                ? null
                : request.details().stream().map(detail -> toInvoiceDetail(id, detail)).toList();
        EInvoiceStatus status = request.status() == null ? null : parseInvoiceStatus(request.status());
        return ContractApiMapper.from(contractUseCases.updateInvoice(
                id,
                request.contractId(),
                request.paymentDate(),
                request.dueDate(),
                request.totalAmount(),
                status,
                invoiceDetails));
    }

    @GetMapping("/invoices/{id}/details")
    public List<InvoiceDetailDto> invoiceDetails(@PathVariable UUID id) {
        return contractUseCases.getInvoiceDetails(id).stream()
                .map(ContractApiMapper::from)
                .toList();
    }

    @GetMapping({"/receipts", "/Receipt"})
    public List<ReceiptDto> getReceipts() {
        return contractUseCases.getReceipts().stream().map(ContractApiMapper::from).toList();
    }

    @GetMapping({"/receipts/{id}", "/Receipt/{id}"})
    public ReceiptDto getReceipt(@PathVariable UUID id) {
        return ContractApiMapper.from(contractUseCases.getReceipt(id));
    }

    @GetMapping({"/receipts/invoice/{invoiceId}", "/Receipt/by-invoice/{invoiceId}"})
    public ReceiptDto getReceiptByInvoice(@PathVariable UUID invoiceId) {
        return ContractApiMapper.from(contractUseCases.getReceiptByInvoice(invoiceId));
    }

    @GetMapping({"/Receipt/{id}/exists", "/receipts/{id}/exists"})
    public boolean receiptExists(@PathVariable("id") UUID id) {
        return contractUseCases.receiptExists(id);
    }

    @GetMapping({"/Receipt/by-ids", "/receipts/by-ids"})
    public List<ReceiptDto> receiptsByIds(@RequestParam List<UUID> ids) {
        return contractUseCases.getReceiptsByIds(ids).stream().map(ContractApiMapper::from).toList();
    }

    @GetMapping({"/Receipt/by-account/{accountId}", "/receipts/by-account/{accountId}"})
    public List<ReceiptDto> receiptsByAccount(@PathVariable UUID accountId) {
        return contractUseCases.getReceiptsByAccount(accountId).stream()
                .map(ContractApiMapper::from)
                .toList();
    }

    @GetMapping({"/Receipt/by-payment-method/{paymentMethod}", "/receipts/by-payment-method/{paymentMethod}"})
    public List<ReceiptDto> receiptsByPaymentMethod(@PathVariable String paymentMethod) {
        return contractUseCases.getReceiptsByPaymentMethod(parsePaymentMethod(paymentMethod)).stream()
                .map(ContractApiMapper::from)
                .toList();
    }

    @GetMapping({"/Receipt/by-payment-date", "/receipts/by-payment-date"})
    public RecordBaseCursorPage<ReceiptDto> receiptsByPaymentDate(
            @RequestParam String paymentDate,
            @RequestParam(required = false) UUID cursor,
            @RequestParam(defaultValue = "20") int pageSize) {
        LocalDate date = parsePaymentDate(paymentDate);
        return cursorPage(
                contractUseCases.getReceiptsByPaymentDate(date, cursor, pageSize),
                pageSize,
                ReceiptModel::getReceiptId,
                ContractApiMapper::from);
    }

    @PostMapping({"/receipts", "/Receipt"})
    public ResponseEntity<ReceiptDto> addReceipt(
            @Valid @RequestBody ReceiptRequest request) {
        ReceiptModel receipt = new ReceiptModel(
                request.invoiceId(),
                request.createdByAccountId(),
                parsePaymentMethod(request.paymentMethod()),
                request.amount(),
                request.paymentDate() == null ? LocalDateTime.now() : request.paymentDate(),
                request.transactionReference(),
                request.gatewayTransactionNumber(),
                request.transactionInfo(),
                request.bankName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ContractApiMapper.from(contractUseCases.createReceipt(receipt)));
    }

    @PutMapping({"/Receipt/{receiptId}/invoice/{invoiceId}", "/receipts/{receiptId}/invoice/{invoiceId}"})
    public ReceiptDto updateReceipt(
            @PathVariable UUID receiptId,
            @PathVariable UUID invoiceId,
            @Valid @RequestBody ReceiptUpdateRequest request) {
        return ContractApiMapper.from(contractUseCases.updateReceipt(
                receiptId,
                invoiceId,
                request.paymentDate(),
                request.amount(),
                request.transactionInfo()));
    }

    @GetMapping({"/contacts", "/Contact"})
    public List<ContactDto> getContacts() {
        return contractUseCases.getContacts().stream().map(ContractApiMapper::from).toList();
    }

    @GetMapping("/contacts/{id}")
    public ContactDto getContact(@PathVariable UUID id) {
        return ContractApiMapper.from(contractUseCases.getContact(id));
    }

    @PostMapping({"/contacts", "/Contact"})
    public ResponseEntity<ContactDto> addContact(@Valid @RequestBody ContactRequest request) {
        ContactInfoModel contact = new ContactInfoModel(
                request.email(), request.phone(), request.address(), request.socialLink());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ContractApiMapper.from(contractUseCases.createContact(contact)));
    }

    @PutMapping({"/contacts/{id}", "/Contact/{id}"})
    public ContactDto updateContact(
            @PathVariable UUID id,
            @Valid @RequestBody ContactRequest request) {
        ContactInfoModel changes = new ContactInfoModel(
                request.email(), request.phone(), request.address(), request.socialLink());
        return ContractApiMapper.from(contractUseCases.updateContact(id, changes));
    }

    @DeleteMapping({"/contacts/{id}", "/Contact/{id}"})
    public ResponseEntity<Void> deleteContact(@PathVariable UUID id) {
        contractUseCases.deleteContact(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping({"/contacts/consultation", "/Contact/consultation"})
    public ResponseEntity<Map<String, String>> sendConsultation(
            @Valid @RequestBody ConsultationRequest request,
            HttpServletRequest httpRequest) {
        String clientIp = httpRequest.getRemoteAddr();
        String forwardedFor = httpRequest.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            clientIp = forwardedFor.split(",", 2)[0].trim();
        }
        if (!consultationRateLimiter.allow(clientIp)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("error", "Too many consultation requests. Please try again later."));
        }
        if (!request.phone().matches("^0[235789]\\d{8}$")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Phone number is invalid.");
        }
        String recipientEmail = contractUseCases.sendConsultation(
                request.name(),
                request.phone(),
                request.senderEmail(),
                request.premiseName(),
                request.message());
        return ResponseEntity.ok(Map.of("recipientEmail", recipientEmail));
    }

    private RecordBaseCursorPage<ContractDto> contractPage(
            UUID cursor, int pageSize, EContractStatus status,
            boolean includeViolations, boolean includeInvoices) {
        return cursorPage(
                contractUseCases.getContracts(cursor, pageSize, status),
                pageSize,
                ContractModel::getContractId,
                contract -> ContractApiMapper.from(contract, includeViolations, includeInvoices));
    }

    private RecordBaseCursorPage<RegulationDto> regulationPage(
            UUID cursor, int pageSize, Boolean active) {
        return cursorPage(
                contractUseCases.getRegulations(cursor, pageSize, active),
                pageSize,
                RegulationModel::getRegulationId,
                ContractApiMapper::from);
    }

    private RecordBaseCursorPage<InvoiceDto> invoicePage(
            UUID cursor, int pageSize, EInvoiceStatus status,
            boolean includeDetails, boolean includeReceipt) {
        return cursorPage(
                contractUseCases.getInvoices(cursor, pageSize, status),
                pageSize,
                MonthlyInvoiceModel::getInvoiceId,
                invoice -> ContractApiMapper.from(invoice, includeDetails, includeReceipt));
    }

    private <S, T> RecordBaseCursorPage<T> cursorPage(
            List<S> rows, int pageSize, Function<S, UUID> id, Function<S, T> mapper) {
        boolean hasMore = rows.size() > pageSize;
        List<S> items = hasMore ? rows.subList(0, pageSize) : rows;
        List<T> responseItems = items.stream().map(mapper).toList();
        UUID nextCursor = items.isEmpty() ? null : id.apply(items.get(items.size() - 1));
        return new RecordBaseCursorPage<>(responseItems, nextCursor, hasMore);
    }

    private InvoiceDetailModel toInvoiceDetail(UUID invoiceId, DetailRequest detail) {
        if (detail.detailId() != null && detail.detailId() > 0) {
            return new InvoiceDetailModel(
                    detail.detailId(), invoiceId, detail.premiseId(), detail.rentalPrice(),
                    detail.electricityFee(), detail.waterFee(), detail.garbageFee());
        }
        return new InvoiceDetailModel(
                invoiceId, detail.premiseId(), detail.rentalPrice(),
                detail.electricityFee(), detail.waterFee(), detail.garbageFee());
    }

    private EContractStatus parseContractStatus(String value) {
        String normalized = value.replaceAll("([a-z0-9])([A-Z])", "$1_$2")
                .replace('-', '_').toUpperCase(Locale.ROOT);
        try {
            return EContractStatus.valueOf(normalized);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contract status is invalid");
        }
    }

    private EInvoiceStatus parseInvoiceStatus(String value) {
        String normalized = value.replaceAll("([a-z0-9])([A-Z])", "$1_$2")
                .replace('-', '_').toUpperCase(Locale.ROOT);
        try {
            return EInvoiceStatus.valueOf(normalized);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invoice status is invalid");
        }
    }

    private EReceiptPaymentMethod parsePaymentMethod(String value) {
        return Arrays.stream(EReceiptPaymentMethod.values())
                .filter(method -> method.name().replace("_", "").equalsIgnoreCase(value.replace("_", "")))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Payment method is invalid"));
    }

    private LocalDate parsePaymentDate(String value) {
        try {
            return LocalDate.parse(value);
        } catch (java.time.format.DateTimeParseException ignored) {
            try {
                return LocalDateTime.parse(value).toLocalDate();
            } catch (java.time.format.DateTimeParseException ignoredLocal) {
                try {
                    return OffsetDateTime.parse(value).toLocalDate();
                } catch (java.time.format.DateTimeParseException exception) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment date is invalid", exception);
                }
            }
        }
    }
}
