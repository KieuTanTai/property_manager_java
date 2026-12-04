package com.example.contract.application.usecase;

import com.example.contract.model.ContractViolationModel;
import com.example.contract.model.InvoiceDetailModel;
import com.example.contract.model.MonthlyInvoiceModel;
import com.example.contract.model.ReceiptModel;

import java.util.List;

public interface ContractUseCase {

    ContractViolationModel addViolation(ContractViolationModel violation);

    ContractViolationModel updateViolation(ContractViolationModel violation);

    MonthlyInvoiceModel addInvoice(MonthlyInvoiceModel invoice, List<InvoiceDetailModel> details);

    MonthlyInvoiceModel updateInvoice(MonthlyInvoiceModel invoice, List<InvoiceDetailModel> details);

    ReceiptModel addReceipt(ReceiptModel receipt);

    ReceiptModel updateReceipt(ReceiptModel receipt);
}
