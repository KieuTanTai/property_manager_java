package com.example.contract.application.usecase;

import com.example.contract.model.*;
import com.example.shared.enums.EReceiptPaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ContractManagementUseCase {

    List<ContractModel> getContracts(UUID cursor, int pageSize, EContractStatus status);

    Optional<ContractModel> getContract(UUID id);

    ContractModel createContract(ContractModel contract, List<UUID> regulationIds);

    ContractModel createContract(ContractModel contract, List<UUID> regulationIds, List<UUID> premiseIds);

    ContractModel updateContract(
            UUID id, UUID accountId, BigDecimal deposit, BigDecimal rentalPrice,
            LocalDateTime premiseReturnDate, EContractStatus status,
            LocalDateTime terminationDate, List<UUID> regulationIds);

    ContractModel handleCustomerPendingContractAction(UUID contractId, UUID accountId, String action);

    ContractModel terminateContract(UUID id, LocalDateTime terminationDate);

    List<RegulationModel> getRegulations(UUID cursor, int pageSize, Boolean active);

    RegulationModel getRegulation(UUID id);

    RegulationModel getRegulationByName(String name);

    RegulationModel createRegulation(RegulationModel regulation);

    RegulationModel updateRegulation(UUID id, RegulationModel changes);

    void deactivateRegulation(UUID id);

    List<ContractViolationModel> getViolations(UUID cursor, int pageSize);

    ContractViolationModel getViolation(UUID id);

    ContractViolationModel createViolation(ContractViolationModel violation);

    List<ContractViolationModel> getViolationsByContract(UUID contractId);

    List<ContractViolationModel> getViolationsByContent(String content, UUID cursor, int pageSize);

    List<ContractViolationModel> getViolationsByDateRange(
            LocalDateTime from, LocalDateTime to, UUID cursor, int pageSize);

    List<ContractViolationModel> getViolationsByStatus(boolean resolved, UUID cursor, int pageSize);

    ContractViolationModel updateViolation(
            UUID id, UUID contractId, String content, BigDecimal penalty,
            LocalDateTime violationDate, LocalDateTime dueDate, boolean resolved);

    void deleteViolation(UUID id);

    List<MonthlyInvoiceModel> getInvoices(UUID cursor, int pageSize, EInvoiceStatus status);

    MonthlyInvoiceModel getInvoice(UUID id);

    MonthlyInvoiceModel createInvoice(MonthlyInvoiceModel invoice, List<InvoiceDetailModel> details);

    List<MonthlyInvoiceModel> getInvoicesByContract(UUID contractId);

    List<InvoiceDetailModel> getInvoiceDetails(UUID invoiceId);

    MonthlyInvoiceModel updateInvoice(
            UUID id, UUID contractId, LocalDateTime paymentDate, LocalDateTime dueDate,
            BigDecimal totalAmount, EInvoiceStatus status, List<InvoiceDetailModel> details);

    List<ReceiptModel> getReceipts();

    ReceiptModel getReceipt(UUID id);

    ReceiptModel getReceiptByInvoice(UUID invoiceId);

    ReceiptModel createReceipt(ReceiptModel receipt);

    boolean receiptExists(UUID id);

    List<ReceiptModel> getReceiptsByIds(List<UUID> ids);

    List<ReceiptModel> getReceiptsByAccount(UUID accountId);

    List<ReceiptModel> getReceiptsByPaymentMethod(EReceiptPaymentMethod paymentMethod);

    List<ReceiptModel> getReceiptsByPaymentDate(
            LocalDate date, UUID cursor, int pageSize);

    ReceiptModel updateReceipt(
            UUID receiptId, UUID invoiceId, LocalDateTime paymentDate,
            BigDecimal amount, String transactionInfo);

    List<ContactInfoModel> getContacts();

    ContactInfoModel getContact(UUID id);

    ContactInfoModel createContact(ContactInfoModel contact);

    ContactInfoModel updateContact(UUID id, ContactInfoModel changes);

    void deleteContact(UUID id);

    String sendConsultation(
            String name, String phone, String senderEmail,
            String premiseName, String message);
}
