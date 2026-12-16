package com.team24.blockmate.data.seed;

import com.team24.blockmate.data.entity.Absence;
import com.team24.blockmate.data.entity.BillParticipant;
import com.team24.blockmate.data.entity.BillRecord;
import com.team24.blockmate.data.entity.Building;
import com.team24.blockmate.data.entity.Listing;
import com.team24.blockmate.data.entity.Notice;
import com.team24.blockmate.data.entity.NoticeRead;
import com.team24.blockmate.data.entity.Payment;
import com.team24.blockmate.data.entity.Person;
import com.team24.blockmate.data.entity.RentAgreement;
import com.team24.blockmate.data.entity.RentPayment;
import com.team24.blockmate.data.entity.Unit;

import java.util.ArrayList;
import java.util.List;

/** Every fact the demo starts with. The ledger is not here: LedgerBootstrap builds it from bills and payments. */
public class SeedData {

    public Building building;
    public final List<Unit> units = new ArrayList<>();
    public final List<Person> people = new ArrayList<>();
    public final List<Absence> absences = new ArrayList<>();
    public final List<BillRecord> bills = new ArrayList<>();
    public final List<BillParticipant> participants = new ArrayList<>();
    public final List<Payment> payments = new ArrayList<>();
    public final List<RentAgreement> rentAgreements = new ArrayList<>();
    public final List<RentPayment> rentPayments = new ArrayList<>();
    public final List<Notice> notices = new ArrayList<>();
    public final List<NoticeRead> noticeReads = new ArrayList<>();
    public final List<Listing> listings = new ArrayList<>();
}
