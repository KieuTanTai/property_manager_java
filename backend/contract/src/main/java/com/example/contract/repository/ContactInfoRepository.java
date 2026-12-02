package com.example.contract.repository;

import com.example.contract.model.ContactInfoModel;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface ContactInfoRepository extends JpaRepository<ContactInfoModel, UUID> {
}
