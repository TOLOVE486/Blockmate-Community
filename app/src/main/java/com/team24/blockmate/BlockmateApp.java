package com.team24.blockmate;

import android.app.Application;

import com.team24.blockmate.data.repo.RepositoryProvider;
import com.team24.blockmate.engine.EngineLedgerBootstrap;

/** App-wide setup that must happen before any page asks for the repository. */
public class BlockmateApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        RepositoryProvider.setLedgerBootstrap(new EngineLedgerBootstrap());
    }
}
