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

    @Query(value = """
            select case when exists (
                select 1
                from rented_premise rp
                join contract c on c.contract_id = rp.rented_premise_contract_id
                where rp.rented_premise_premise_id = :premiseId
                  and rp.rented_premise_contract_id <> :excludedContractId
                  and c.contract_status in ('pending_approval', 'pending_signature', 'signed')
            ) then 1 else 0 end
            """, nativeQuery = true)
    int hasOtherActiveContract(
            @Param("premiseId") UUID premiseId,
            @Param("excludedContractId") UUID excludedContractId);
}
