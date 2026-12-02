package com.example.contract.repository;

import com.example.contract.model.InvoiceDetailModel;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface InvoiceDetailRepository extends JpaRepository<InvoiceDetailModel, Integer> {

    List<InvoiceDetailModel> findByInvoiceDetailInvoiceId(UUID invoiceId);

    void deleteByInvoiceDetailInvoiceId(UUID invoiceId);
}
