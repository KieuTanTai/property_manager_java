package com.example.premise.repository;

import com.example.premise.model.RentedPremiseId;
import com.example.premise.model.RentedPremiseModel;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RentedPremiseRepository extends JpaRepository<RentedPremiseModel, RentedPremiseId> {
    List<RentedPremiseModel> findAllByIdContractId(UUID contractId);

    @Query("select count(r) > 0 from RentedPremiseModel r where r.id.premiseId = :premiseId")
    boolean existsByPremiseId(@Param("premiseId") UUID premiseId);
}
