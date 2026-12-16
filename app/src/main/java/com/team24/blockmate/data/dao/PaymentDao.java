package com.team24.blockmate.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.team24.blockmate.data.entity.Payment;

import java.util.List;

@Dao
public interface PaymentDao {

    @Insert
    long insert(Payment payment);

    @Insert
    void insertAll(List<Payment> payments);

    @Query("SELECT * FROM payments WHERE unitId = :unitId ORDER BY paidOn DESC, id DESC")
    List<Payment> getForUnit(long unitId);

    @Query("SELECT * FROM payments WHERE id = :paymentId")
    Payment getById(long paymentId);

    @Query("UPDATE payments SET status = :status WHERE id = :paymentId")
    void updateStatus(long paymentId, String status);

    @Query("DELETE FROM payments")
    void deleteAll();
}
