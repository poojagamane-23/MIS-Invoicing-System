package com.codeb.ims.auth;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface UserAccountRepository extends JpaRepository<UserAccount,Long> {
    Optional<UserAccount> findByEmail(String email);
    boolean existsByEmail(String email);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select u from UserAccount u where u.verifyHash=:hash")
    Optional<UserAccount> lockVerification(@Param("hash") String hash);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select u from UserAccount u where u.resetHash=:hash")
    Optional<UserAccount> lockReset(@Param("hash") String hash);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select u from UserAccount u where u.email=:email")
    Optional<UserAccount> lockEmail(@Param("email") String email);
}
