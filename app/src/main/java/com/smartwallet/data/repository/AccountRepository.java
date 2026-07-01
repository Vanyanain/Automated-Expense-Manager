package com.smartwallet.data.repository;

import androidx.lifecycle.LiveData;

import com.smartwallet.data.local.dao.AccountDao;
import com.smartwallet.data.local.entity.AccountEntity;
import com.smartwallet.data.model.AccountBalance;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class AccountRepository {

    private final AccountDao dao;

    @Inject
    public AccountRepository(AccountDao dao) {
        this.dao = dao;
    }

    public LiveData<List<AccountEntity>> getAllActive() {
        return dao.getAllActive();
    }

    public LiveData<List<AccountBalance>> getAllBalances() {
        return dao.getAllBalances();
    }

    public AccountEntity getByIdSync(long id) {
        return dao.getByIdSync(id);
    }

    public long insert(AccountEntity a) {
        return dao.insert(a);
    }
}
