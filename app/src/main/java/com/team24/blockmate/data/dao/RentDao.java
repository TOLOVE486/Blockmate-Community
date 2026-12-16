package com.team24.blockmate.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.team24.blockmate.data.entity.RentAgreement;
import com.team24.blockmate.data.entity.RentPayment;

import java.util.List;

@Dao
public interface RentDao {

    @Insert
    void insertAgreements(List<RentAgreement> agreements);

    @Update
    void updateAgreement(RentAgreement agreement);

    @Insert
    long insertPayment(RentPayment payment);

    @Insert
    void insertPayments(List<RentPayment> payments);

    /** The tenant's most recent lease. */
    @Query("SELECT * FROM rent_agreements WHERE tenantId = :tenantId ORDER BY startDate DESC, id DESC LIMIT 1")
    RentAgreement getAgreementForTenant(long tenantId);

    @Query("SELECT * FROM rent_agreements WHERE id = :agreementId")
    RentAgreement getAgreementById(long agreementId);

    @Query("SELECT * FROM rent_payments WHERE id = :paymentId")
    RentPayment getPaymentById(long paymentId);

    @Query("SELECT * FROM rent_agreements ORDER BY tenantId, startDate")
    List<RentAgreement> getAllAgreements();

    @Query("SELECT * FROM rent_payments WHERE agreementId = :agreementId ORDER BY paidOn, id")
    List<RentPayment> getPayments(long agreementId);

    @Query("UPDATE rent_payments SET status = :status WHERE id = :paymentId")
    void updatePaymentStatus(long paymentId, String status);

    @Query("DELETE FROM rent_agreements")
    void deleteAllAgreements();

    @Query("DELETE FROM rent_payments")
    void deleteAllPayments();
}
