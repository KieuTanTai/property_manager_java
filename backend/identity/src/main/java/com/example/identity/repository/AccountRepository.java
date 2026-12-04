package com.example.identity.repository;

import com.example.identity.models.account.AccountModel;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.UUID;

public interface AccountRepository extends JpaRepository<AccountModel, UUID> {
    List<AccountModel> findAllByOrderByAccountIdAsc();

    Optional<AccountModel> findByEmailIgnoreCase(String email);

    Optional<AccountModel> findByGoogleId(String googleId);

    boolean existsByEmailIgnoreCase(String email);

    @Query("""
            select distinct account from AccountModel account
            where (:cursor is null or account.accountId < :cursor)
              and (:active is null or account.active = :active)
            order by account.accountId desc
            """)
    List<AccountModel> findCursorPage(
            @Param("cursor") UUID cursor,
            @Param("active") Boolean active,
            Pageable pageable);

    @Query("""
            select distinct account from AccountModel account
            join account.roleLinks roleLink
            join roleLink.role role
            where lower(role.code) = lower(:roleCode)
            order by account.accountId
            """)
    List<AccountModel> findByRoleCode(@Param("roleCode") String roleCode);
}
