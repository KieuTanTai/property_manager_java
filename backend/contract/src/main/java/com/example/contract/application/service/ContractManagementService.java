package com.example.contract.application.service;

import com.example.contract.application.ConsultationEmailSender;
import com.example.contract.application.PremiseSynchronizer;
import com.example.contract.application.usecase.ContractManagementUseCase;
import com.example.contract.application.usecase.ContractUseCase;
import com.example.contract.model.*;
import com.example.contract.repository.*;
import com.example.shared.enums.EReceiptPaymentMethod;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class ContractManagementService implements ContractManagementUseCase {

    private final ContractRepository contracts;
    private final RegulationRepository regulations;
    private final ViolationRepository violations;
    private final InvoiceRepository invoices;
    private final InvoiceDetailRepository details;
    private final ReceiptRepository receipts;
    private final ContactInfoRepository contacts;
    private final ContractUseCase useCases;
    private final ConsultationEmailSender emailSender;
    private final PremiseSynchronizer premiseSynchronizer;

    public ContractManagementService(
            ContractRepository contracts,
            RegulationRepository regulations,
            ViolationRepository violations,
            InvoiceRepository invoices,
            InvoiceDetailRepository details,
            ReceiptRepository receipts,
            ContactInfoRepository contacts,
            ContractUseCase useCases,
            ConsultationEmailSender emailSender,
            PremiseSynchronizer premiseSynchronizer) {
        this.contracts = contracts;
        this.regulations = regulations;
        this.violations = violations;
        this.invoices = invoices;
        this.details = details;
        this.receipts = receipts;
        this.contacts = contacts;
        this.useCases = useCases;
        this.emailSender = emailSender;
        this.premiseSynchronizer = premiseSynchronizer;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ContractModel> getContracts(UUID cursor, int pageSize, EContractStatus status) {
        PageRequest page = pageRequest(pageSize, "contractId");
        if (status == null) {
            return cursor == null
                    ? contracts.findAll(page).getContent()
                    : contracts.findByContractIdLessThan(cursor, page);
        }
        return cursor == null
                ? contracts.findByContractStatus(status, page)
                : contracts.findByContractStatusAndContractIdLessThan(status, cursor, page);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ContractModel> getContract(UUID id) {
        return contracts.findById(id);
    }

    @Override
    public ContractModel createContract(ContractModel contract, List<UUID> regulationIds) {
        return createContract(contract, regulationIds, null);
    }

    @Override
    public ContractModel createContract(
            ContractModel contract, List<UUID> regulationIds, List<UUID> premiseIds) {
        requireNonEmptyId(contract.getContractAccountId(), "Account id is required");
        if (contract.getContractPremiseReturnDate() == null
                || !contract.getContractPremiseReturnDate().isAfter(LocalDateTime.now(ZoneOffset.UTC))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Premise return date must be in the future");
        }
        if (premiseIds == null || premiseIds.isEmpty()
                || premiseIds.stream().anyMatch(id -> id == null || new UUID(0, 0).equals(id))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one valid premise id is required");
        }
        List<RegulationModel> selected = findRegulations(regulationIds, true);
        ContractModel saved = contracts.save(contract);
        saved.setContractRegulations(selected);
        saved = contracts.save(saved);
        BigDecimal rentalPrice = premiseSynchronizer.assignPremises(saved.getContractId(), premiseIds);
        saved.setContractRentalPrice(rentalPrice == null ? BigDecimal.ZERO : rentalPrice);
        saved = contracts.save(saved);
        return saved;
    }

    @Override
    public ContractModel updateContract(
            UUID id, UUID accountId, BigDecimal deposit, BigDecimal rentalPrice,
            LocalDateTime premiseReturnDate, EContractStatus requestedStatus,
            LocalDateTime terminationDate, List<UUID> regulationIds) {
        requireNonEmptyId(accountId, "Account id is required");
        ContractModel contract = getContractOrThrow(id);
        EContractStatus targetStatus = requestedStatus == null ? contract.getContractStatus() : requestedStatus;
        boolean retryingEndedStatus = isSameEndedStatus(contract, targetStatus);
        validateContractUpdate(contract, accountId, deposit, rentalPrice, premiseReturnDate,
                targetStatus, terminationDate, regulationIds);
        LocalDateTime effectiveTerminationDate = retryingEndedStatus && terminationDate == null
                ? contract.getContractTerminationDate()
                : terminationDate;
        contract.update(accountId, deposit, rentalPrice, premiseReturnDate, targetStatus, effectiveTerminationDate);
        if (regulationIds != null) {
            contract.setContractRegulations(findRegulations(regulationIds, false));
        }
        ContractModel saved = contracts.save(contract);
        String premiseStatus = switch (targetStatus) {
            case PENDING_APPROVAL, PENDING_SIGNATURE -> "Pending";
            case SIGNED -> "Rented";
            case CANCELED, EXPIRED, TERMINATED -> "Available";
        };
        try {
            premiseSynchronizer.setPremisesStatus(id, premiseStatus);
        } catch (RuntimeException exception) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Contract updated; premise synchronization failed",
                    exception);
        }
        return saved;
    }

    @Override
    @Transactional
    public ContractModel handleCustomerPendingContractAction(UUID contractId, UUID accountId, String action) {
        requireNonEmptyId(contractId, "Contract id is required");
        requireNonEmptyId(accountId, "Account id is required");
        EContractStatus requestedStatus = switch (action == null ? "" : action) {
            case "Sign" -> EContractStatus.SIGNED;
            case "Cancel" -> EContractStatus.CANCELED;
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Action must be Sign or Cancel.");
        };

        ContractModel current = getContractOrThrow(contractId);
        if (!current.getContractAccountId().equals(accountId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "This contract does not belong to the authenticated customer.");
        }
        if (current.getContractStatus() != EContractStatus.PENDING_SIGNATURE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Customer action does not match the contract's pending state.");
        }

        return updateContract(
                contractId,
                current.getContractAccountId(),
                current.getContractDeposit(),
                current.getContractRentalPrice(),
                current.getContractPremiseReturnDate(),
                requestedStatus,
                requestedStatus == EContractStatus.CANCELED ? current.getContractTerminationDate() : null,
                null);
    }

    @Override
    public ContractModel terminateContract(UUID id, LocalDateTime terminationDate) {
        ContractModel contract = getContractOrThrow(id);
        if (terminationDate.isBefore(LocalDateTime.now(ZoneOffset.UTC))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Termination date cannot be in the past");
        }
        if (contract.getContractTerminationDate() != null
                || contract.getContractStatus() == EContractStatus.TERMINATED
                || contract.getContractStatus() == EContractStatus.EXPIRED
                || contract.getContractStatus() == EContractStatus.CANCELED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Contract is already ended");
        }
        contract.terminate(terminationDate);
        ContractModel saved = contracts.save(contract);
        try {
            premiseSynchronizer.releasePremises(id);
        } catch (RuntimeException exception) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Contract ended; premise synchronization will retry",
                    exception);
        }
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RegulationModel> getRegulations(UUID cursor, int pageSize, Boolean active) {
        PageRequest page = pageRequest(pageSize, "regulationId");
        if (active == null) {
            return cursor == null
                    ? regulations.findAll(page).getContent()
                    : regulations.findByRegulationIdLessThan(cursor, page);
        }
        return cursor == null
                ? regulations.findByRegulationIsActive(active, page)
                : regulations.findByRegulationIsActiveAndRegulationIdLessThan(active, cursor, page);
    }

    @Override
    @Transactional(readOnly = true)
    public RegulationModel getRegulation(UUID id) {
        return regulations.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Override
    @Transactional(readOnly = true)
    public RegulationModel getRegulationByName(String name) {
        return regulations.findByRegulationNameIgnoreCase(name.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Regulation not found"));
    }

    @Override
    public RegulationModel createRegulation(RegulationModel regulation) {
        return regulations.save(regulation);
    }

    @Override
    @Transactional
    public RegulationModel updateRegulation(UUID id, RegulationModel changes) {
        RegulationModel regulation = getRegulation(id);
        regulation.update(
                changes.getRegulationName(),
                changes.getRegulationDescription(),
                changes.getRegulationFineAmount(),
                changes.isRegulationIsActive());
        return regulations.save(regulation);
    }

    @Override
    @Transactional
    public void deactivateRegulation(UUID id) {
        RegulationModel regulation = getRegulation(id);
        regulation.deactivate();
        regulations.save(regulation);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ContractViolationModel> getViolations(UUID cursor, int pageSize) {
        PageRequest page = pageRequest(pageSize, "violationId");
        return cursor == null
                ? violations.findAll(page).getContent()
                : violations.findByViolationIdLessThan(cursor, page);
    }

    @Override
    @Transactional(readOnly = true)
    public ContractViolationModel getViolation(UUID id) {
        return violations.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Override
    public ContractViolationModel createViolation(ContractViolationModel violation) {
        return useCases.addViolation(violation);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ContractViolationModel> getViolationsByContract(UUID contractId) {
        return violations.findByContractId(contractId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ContractViolationModel> getViolationsByContent(String content, UUID cursor, int pageSize) {
        if (content == null || content.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Violation content is required");
        }
        PageRequest page = pageRequest(pageSize, "violationId");
        return cursor == null
                ? violations.findByViolationContentContainingIgnoreCase(content, page)
                : violations.findByViolationContentContainingIgnoreCaseAndViolationIdLessThan(content, cursor, page);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ContractViolationModel> getViolationsByDateRange(
            LocalDateTime from, LocalDateTime to, UUID cursor, int pageSize) {
        if (from.isAfter(to)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "minViolationDate must not be after maxViolationDate");
        }
        PageRequest page = pageRequest(pageSize, "violationId");
        return cursor == null
                ? violations.findByViolationDateBetween(from, to, page)
                : violations.findByViolationDateBetweenAndViolationIdLessThan(from, to, cursor, page);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ContractViolationModel> getViolationsByStatus(boolean resolved, UUID cursor, int pageSize) {
        PageRequest page = pageRequest(pageSize, "violationId");
        return cursor == null
                ? violations.findByViolationIsResolved(resolved, page)
                : violations.findByViolationIsResolvedAndViolationIdLessThan(resolved, cursor, page);
    }

    @Override
    public ContractViolationModel updateViolation(
            UUID id, UUID contractId, String content, BigDecimal penalty,
            LocalDateTime violationDate, LocalDateTime dueDate) {
        return useCases.updateViolation(id, contractId, content, penalty, violationDate, dueDate);
    }

    @Override
    public void deleteViolation(UUID id) {
        useCases.deleteViolation(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MonthlyInvoiceModel> getInvoices(UUID cursor, int pageSize, EInvoiceStatus status) {
        PageRequest page = pageRequest(pageSize, "invoiceId");
        if (status == null) {
            return cursor == null
                    ? invoices.findAll(page).getContent()
                    : invoices.findByInvoiceIdLessThan(cursor, page);
        }
        return cursor == null
                ? invoices.findByInvoiceStatus(status, page)
                : invoices.findByInvoiceStatusAndInvoiceIdLessThan(status, cursor, page);
    }

    @Override
    @Transactional(readOnly = true)
    public MonthlyInvoiceModel getInvoice(UUID id) {
        return invoices.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Override
    public MonthlyInvoiceModel createInvoice(MonthlyInvoiceModel invoice, List<InvoiceDetailModel> invoiceDetails) {
        return useCases.addInvoice(invoice, invoiceDetails);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MonthlyInvoiceModel> getInvoicesByContract(UUID contractId) {
        return invoices.findByInvoiceContractId(contractId);
    }

    @Override
    public MonthlyInvoiceModel updateInvoice(
            UUID id, UUID contractId, LocalDateTime paymentDate, LocalDateTime dueDate,
            BigDecimal totalAmount, EInvoiceStatus status, List<InvoiceDetailModel> invoiceDetails) {
        return useCases.updateInvoice(id, contractId, paymentDate, dueDate, totalAmount, status, invoiceDetails);
    }

    @Override
    @Transactional(readOnly = true)
    public List<InvoiceDetailModel> getInvoiceDetails(UUID invoiceId) {
        return details.findByInvoiceDetailInvoiceId(invoiceId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReceiptModel> getReceipts() {
        return receipts.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public ReceiptModel getReceipt(UUID id) {
        return receipts.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Override
    @Transactional(readOnly = true)
    public ReceiptModel getReceiptByInvoice(UUID invoiceId) {
        return receipts.findByReceiptInvoiceId(invoiceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Override
    public ReceiptModel createReceipt(ReceiptModel receipt) {
        return useCases.addReceipt(receipt);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean receiptExists(UUID id) {
        return receipts.existsById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReceiptModel> getReceiptsByIds(List<UUID> ids) {
        return receipts.findByReceiptIdIn(ids);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReceiptModel> getReceiptsByAccount(UUID accountId) {
        return receipts.findByReceiptCreatedByAccountId(accountId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReceiptModel> getReceiptsByPaymentMethod(EReceiptPaymentMethod paymentMethod) {
        return receipts.findByReceiptPaymentMethod(paymentMethod);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReceiptModel> getReceiptsByPaymentDate(LocalDate date, UUID cursor, int pageSize) {
        PageRequest page = PageRequest.of(
                0,
                validatedPageSize(pageSize) + 1,
                Sort.by(Sort.Direction.DESC, "receiptPaymentDate")
                        .and(Sort.by(Sort.Direction.DESC, "receiptId")));
        LocalDateTime from = date.atStartOfDay();
        LocalDateTime until = date.plusDays(1).atStartOfDay();
        return cursor == null
                ? receipts.findByReceiptPaymentDateGreaterThanEqualAndReceiptPaymentDateLessThan(from, until, page)
                : receipts.findByReceiptPaymentDateGreaterThanEqualAndReceiptPaymentDateLessThanAndReceiptIdLessThan(
                        from, until, cursor, page);
    }

    @Override
    @Transactional
    public ReceiptModel updateReceipt(
            UUID receiptId, UUID invoiceId, LocalDateTime paymentDate,
            BigDecimal amount, String transactionInfo) {
        ReceiptModel receipt = getReceipt(receiptId);
        if (!receipt.getReceiptInvoiceId().equals(invoiceId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Receipt does not belong to invoice");
        }
        receipt.update(paymentDate, amount, transactionInfo);
        return useCases.updateReceipt(receipt);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ContactInfoModel> getContacts() {
        return contacts.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public ContactInfoModel getContact(UUID id) {
        return contacts.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Override
    public ContactInfoModel createContact(ContactInfoModel contact) {
        return contacts.save(contact);
    }

    @Override
    @Transactional
    public ContactInfoModel updateContact(UUID id, ContactInfoModel changes) {
        ContactInfoModel contact = getContact(id);
        contact.update(
                changes.getContactInfoEmail(),
                changes.getContactInfoPhone(),
                changes.getContactInfoAddress(),
                changes.getContactSocialLink());
        return contacts.save(contact);
    }

    @Override
    public void deleteContact(UUID id) {
        contacts.deleteById(id);
    }

    @Override
    public String sendConsultation(
            String name, String phone, String senderEmail, String premiseName, String message) {
        String safeName = name.replace('\r', ' ').replace('\n', ' ').trim();
        String premise = premiseName == null || premiseName.isBlank() ? "Chưa chọn" : premiseName.trim();
        String body = "Yêu cầu tư vấn mới từ website ManagerSpace\n\nHọ tên: " + safeName
                + "\nSố điện thoại: " + phone.trim()
                + "\nEmail: " + senderEmail.trim()
                + "\nMặt bằng quan tâm: " + premise
                + "\nNội dung: " + (message == null || message.isBlank()
                        ? "Vui lòng liên hệ tư vấn." : message.trim());
        return emailSender.send(
                senderEmail.trim(),
                "Yêu cầu tư vấn mặt bằng - " + safeName,
                body);
    }

    private List<RegulationModel> findRegulations(List<UUID> ids, boolean useAllWhenEmpty) {
        if (ids == null || (useAllWhenEmpty && ids.isEmpty())) {
            return regulations.findAll();
        }
        if (ids.isEmpty()) {
            return List.of();
        }
        List<UUID> uniqueIds = ids.stream().distinct().toList();
        List<RegulationModel> selected = regulations.findAllById(new HashSet<>(uniqueIds));
        if (selected.size() != uniqueIds.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "One or more regulation ids were not found");
        }
        return selected;
    }

    private ContractModel getContractOrThrow(UUID id) {
        return contracts.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contract not found"));
    }

    private void validateContractUpdate(
            ContractModel current,
            UUID requestedAccountId,
            BigDecimal requestedDeposit,
            BigDecimal requestedRentalPrice,
            LocalDateTime requestedReturnDate,
            EContractStatus requestedStatus,
            LocalDateTime requestedTerminationDate,
            List<UUID> requestedRegulationIds) {
        if (!current.getContractAccountId().equals(requestedAccountId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contract account id cannot be changed");
        }
        if (requestedDeposit == null || requestedDeposit.signum() <= 0
                || requestedRentalPrice == null || requestedRentalPrice.signum() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Contract deposit and rental price must be greater than zero");
        }
        boolean retryingEndedStatus = isSameEndedStatus(current, requestedStatus);
        LocalDateTime effectiveTerminationDate = retryingEndedStatus && requestedTerminationDate == null
                ? current.getContractTerminationDate()
                : requestedTerminationDate;
        if (isEndedStatus(current.getContractStatus()) && !retryingEndedStatus) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ended contracts cannot be modified");
        }

        boolean endedStatus = requestedStatus == EContractStatus.CANCELED
                || requestedStatus == EContractStatus.EXPIRED
                || requestedStatus == EContractStatus.TERMINATED;
        if (endedStatus) {
            if (requestedDeposit.compareTo(current.getContractDeposit()) != 0
                    || requestedRentalPrice.compareTo(current.getContractRentalPrice()) != 0
                    || !current.getContractPremiseReturnDate().equals(requestedReturnDate)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Contract details cannot change when setting an ended status");
            }
            if (requestedRegulationIds != null) {
                Set<UUID> currentRegulationIds = current.getContractRegulations().stream()
                        .map(RegulationModel::getRegulationId)
                        .collect(java.util.stream.Collectors.toSet());
                if (!currentRegulationIds.equals(new HashSet<>(requestedRegulationIds))) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST, "Contract regulations cannot change when setting an ended status");
                }
            }
            if (retryingEndedStatus && requestedTerminationDate != null
                        && !requestedTerminationDate.equals(current.getContractTerminationDate())) {
                throw new ResponseStatusException(
                            HttpStatus.CONFLICT, "An ended contract's termination date cannot be changed");
            }
        } else if (requestedReturnDate == null
                || !requestedReturnDate.isAfter(LocalDateTime.now(ZoneOffset.UTC))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Premise return date must be in the future");
        }

        if (!isAllowedTransition(current, requestedStatus) && !retryingEndedStatus) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Contract cannot transition from '" + current.getContractStatus()
                            + "' to '" + requestedStatus + "'");
        }

        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        if (requestedStatus == EContractStatus.TERMINATED
                && (effectiveTerminationDate == null
                || effectiveTerminationDate.isAfter(LocalDateTime.now(ZoneOffset.UTC)))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "A termination date at or before the current time is required");
        }
        if (requestedStatus == EContractStatus.EXPIRED
                && !today.isAfter(current.getContractPremiseReturnDate().toLocalDate())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "A contract can only expire after its confirmed premise return date");
        }
    }

    private boolean isSameEndedStatus(ContractModel contract, EContractStatus requestedStatus) {
        return isEndedStatus(contract.getContractStatus()) && contract.getContractStatus() == requestedStatus;
    }

    private boolean isEndedStatus(EContractStatus status) {
        return status == EContractStatus.CANCELED
                || status == EContractStatus.EXPIRED
                || status == EContractStatus.TERMINATED;
    }

    private boolean isAllowedTransition(ContractModel current, EContractStatus next) {
        return switch (current.getContractStatus()) {
            case PENDING_APPROVAL -> next == EContractStatus.PENDING_APPROVAL
                    || next == EContractStatus.PENDING_SIGNATURE
                    || next == EContractStatus.CANCELED;
            case PENDING_SIGNATURE -> next == EContractStatus.PENDING_SIGNATURE
                    || next == EContractStatus.SIGNED
                    || next == EContractStatus.CANCELED;
            case SIGNED -> next == EContractStatus.SIGNED
                    || next == EContractStatus.TERMINATED
                    || next == EContractStatus.EXPIRED
                    && !LocalDate.now(ZoneOffset.UTC).isBefore(
                    current.getContractPremiseReturnDate().toLocalDate());
            case CANCELED, EXPIRED, TERMINATED -> false;
        };
    }

    private void requireNonEmptyId(UUID id, String message) {
        if (id == null || new UUID(0, 0).equals(id)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
    }

    private PageRequest pageRequest(int pageSize, String sortProperty) {
        return PageRequest.of(
                0,
                validatedPageSize(pageSize) + 1,
                Sort.by(Sort.Direction.DESC, sortProperty));
    }

    private int validatedPageSize(int pageSize) {
        if (pageSize < 1 || pageSize > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "pageSize must be between 1 and 100");
        }
        return pageSize;
    }
}
