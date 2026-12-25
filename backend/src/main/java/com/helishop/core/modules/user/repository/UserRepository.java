package com.helishop.core.modules.user.repository;

import com.helishop.core.modules.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long>, org.springframework.data.jpa.repository.JpaSpecificationExecutor<User> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select u from User u where u.id = :id and u.role in (com.helishop.core.common.constants.UserRole.ROLE_CUSTOMER, com.helishop.core.common.constants.UserRole.ROLE_SELLER)")
    Optional<User> findManagedAccountWithLock(@org.springframework.data.repository.query.Param("id") Long id);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select u from User u where u.id = :id")
    Optional<User> findByIdWithLock(@org.springframework.data.repository.query.Param("id") Long id);
    @org.springframework.data.jpa.repository.Query("select count(s) > 0 from Shop s where s.owner.id = :id and s.paused = true")
    boolean hasPausedShop(@org.springframework.data.repository.query.Param("id") Long id);

    Optional<User> findByEmail(String email);
    Optional<User> findByGmailKey(String gmailKey);
    boolean existsByGmailKey(String gmailKey);

    // Before gmail_key, users could register dotted or tagged variants of the same inbox.
    @org.springframework.data.jpa.repository.Query("""
            select count(u) > 0 from User u where u.gmailKey is null
              and (lower(u.email) like '%@gmail.com' or lower(u.email) like '%@googlemail.com')
              and replace(substring(lower(u.email), 1,
                    case when locate('+', u.email) > 0 then locate('+', u.email) else locate('@', u.email) end - 1),
                    '.', '') = :mailbox
            """)
    boolean existsLegacyGmail(@org.springframework.data.repository.query.Param("mailbox") String mailbox);
    Optional<User> findByGoogleSubject(String googleSubject);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select u from User u where u.email = :email")
    Optional<User> findByEmailWithLock(@org.springframework.data.repository.query.Param("email") String email);
    boolean existsByEmail(String email);
    Optional<User> findByPhone(String phone);
    boolean existsByPhone(String phone);
}

