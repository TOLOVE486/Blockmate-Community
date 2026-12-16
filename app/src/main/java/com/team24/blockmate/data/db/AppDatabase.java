package com.team24.blockmate.data.db;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;

import com.team24.blockmate.data.dao.BillDao;
import com.team24.blockmate.data.dao.BuildingDao;
import com.team24.blockmate.data.dao.LedgerDao;
import com.team24.blockmate.data.dao.ListingDao;
import com.team24.blockmate.data.dao.NoticeDao;
import com.team24.blockmate.data.dao.PaymentDao;
import com.team24.blockmate.data.dao.PersonDao;
import com.team24.blockmate.data.dao.RentDao;
import com.team24.blockmate.data.entity.Absence;
import com.team24.blockmate.data.entity.BillParticipant;
import com.team24.blockmate.data.entity.BillRecord;
import com.team24.blockmate.data.entity.Building;
import com.team24.blockmate.data.entity.LedgerEntry;
import com.team24.blockmate.data.entity.Listing;
import com.team24.blockmate.data.entity.Notice;
import com.team24.blockmate.data.entity.NoticeRead;
import com.team24.blockmate.data.entity.Payment;
import com.team24.blockmate.data.entity.Person;
import com.team24.blockmate.data.entity.RentAgreement;
import com.team24.blockmate.data.entity.RentPayment;
import com.team24.blockmate.data.entity.Unit;

@Database(
        entities = {
                Building.class, Unit.class, Person.class, Absence.class,
                BillRecord.class, BillParticipant.class, LedgerEntry.class, Payment.class,
                RentAgreement.class, RentPayment.class, Notice.class, NoticeRead.class, Listing.class
        },
        version = 1,
        exportSchema = false)
@TypeConverters(Converters.class)
public abstract class AppDatabase extends RoomDatabase {

    private static final String DB_NAME = "blockmate.db";
    private static volatile AppDatabase instance;

    public abstract BuildingDao buildingDao();

    public abstract PersonDao personDao();

    public abstract BillDao billDao();

    public abstract LedgerDao ledgerDao();

    public abstract PaymentDao paymentDao();

    public abstract RentDao rentDao();

    public abstract NoticeDao noticeDao();

    public abstract ListingDao listingDao();

    /**
     * Main-thread queries are allowed deliberately: the whole dataset is a few hundred rows on one
     * device, and it keeps every page's code synchronous and simple. A production app would move
     * these calls to a background executor or LiveData.
     */
    public static AppDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(context.getApplicationContext(), AppDatabase.class, DB_NAME)
                            .allowMainThreadQueries()
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return instance;
    }
}
